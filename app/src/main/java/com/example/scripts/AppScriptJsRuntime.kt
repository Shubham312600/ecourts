package com.example.scripts

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.WebSettings
import android.webkit.WebView
import com.example.data.ScriptUiButtonConfig
import com.example.data.parseScriptUiButtonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.resume

/**
 * Commands emitted by a custom JavaScript extension inside the isolated sandbox.
 */
sealed interface JsScriptCommand {
    data class AddUiButton(val button: ScriptUiButtonConfig) : JsScriptCommand
    data class RemoveUiButton(val buttonId: String) : JsScriptCommand
    data class Toast(val message: String) : JsScriptCommand
    data class ShowResult(val title: String, val content: String) : JsScriptCommand
    data class CopyToClipboard(val text: String) : JsScriptCommand
    data class NavigateTab(val tabName: String) : JsScriptCommand
    data class AskAi(val prompt: String) : JsScriptCommand
    data class CreateReminder(val title: String, val dateIso: String, val time24h: String) : JsScriptCommand
    data class RememberFact(val title: String, val content: String) : JsScriptCommand
    data class ToggleSetting(val key: String, val enabled: Boolean) : JsScriptCommand
}

data class JsScriptExecutionResult(
    val ok: Boolean,
    val returnValue: String = "",
    val consoleLines: List<String> = emptyList(),
    val commands: List<JsScriptCommand> = emptyList(),
    val updatedStorageJson: String? = null,
    val errorMessage: String? = null
)

/**
 * Isolated headless WebView JavaScript runtime for running user App Extension Scripts.
 * Security hardening:
 * - Zero network access (blockNetworkLoads = true, blockNetworkImage = true)
 * - Zero file/content/storage/cookie access
 * - Runs on about:blank with strict execution timeout
 * - Only receives the sanitized ScreenSnapshot and emits safe, validated JsScriptCommands.
 */
class AppScriptJsRuntime(private val appContext: Context) {

    private val execMutex = Mutex()
    private var sandboxWebView: WebView? = null
    private var isBootstrapped: Boolean = false

    suspend fun execute(
        scriptId: String,
        scriptName: String,
        code: String,
        snapshot: ScreenSnapshot,
        storageJson: String,
        triggerName: String,
        triggerVars: Map<String, String>,
        timeoutMs: Long = 4_000L
    ): JsScriptExecutionResult = execMutex.withLock {
        if (code.isBlank()) {
            return@withLock JsScriptExecutionResult(ok = true, returnValue = "")
        }
        return@withLock try {
            withTimeout(timeoutMs) {
                withContext(Dispatchers.Main) {
                    val webView = ensureSandboxWebView()
                    val payload = JSONObject().apply {
                        put("scriptId", scriptId)
                        put("scriptName", scriptName)
                        put("code", code)
                        put("screen", snapshot.toFullRuntimeJson())
                        put("storage", runCatching { JSONObject(storageJson) }.getOrElse { JSONObject() })
                        put("trigger", JSONObject().apply {
                            put("event", triggerName)
                            val varsObj = JSONObject()
                            triggerVars.forEach { (k, v) -> varsObj.put(k, v) }
                            put("vars", varsObj)
                        })
                    }

                    val invocation = """
                        (function() {
                            if (typeof window.__ecourtsRunScript !== 'function') {
                                $BOOTSTRAP_JS
                            }
                            return window.__ecourtsRunScript(${JSONObject.quote(payload.toString())});
                        })();
                    """.trimIndent()
                    val rawReturned = evaluateJsSuspend(webView, invocation)
                    parseEnvelope(rawReturned, scriptId)
                }
            }
        } catch (e: Exception) {
            JsScriptExecutionResult(
                ok = false,
                errorMessage = "Script runtime error: ${e.localizedMessage ?: e.javaClass.simpleName}"
            )
        }
    }

    fun destroy() {
        val cleanup = {
            val wv = sandboxWebView
            sandboxWebView = null
            isBootstrapped = false
            if (wv != null) {
                runCatching {
                    wv.stopLoading()
                    wv.destroy()
                }
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            cleanup()
        } else {
            Handler(Looper.getMainLooper()).post(cleanup)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun ensureSandboxWebView(): WebView {
        val existing = sandboxWebView
        if (existing != null && isBootstrapped) return existing

        val wv = existing ?: WebView(appContext).apply {
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = false
                allowFileAccess = false
                allowContentAccess = false
                blockNetworkLoads = true
                blockNetworkImage = true
                cacheMode = WebSettings.LOAD_NO_CACHE
            }
            loadDataWithBaseURL("about:blank", "<!doctype html><html><body></body></html>", "text/html", "UTF-8", null)
        }
        sandboxWebView = wv
        evaluateJsSuspend(wv, BOOTSTRAP_JS)
        isBootstrapped = true
        return wv
    }

    private suspend fun evaluateJsSuspend(webView: WebView, script: String): String =
        suspendCancellableCoroutine { cont ->
            webView.evaluateJavascript(script) { value ->
                if (cont.isActive) {
                    cont.resume(value ?: "null")
                }
            }
        }

    private fun parseEnvelope(rawEvaluated: String, scriptId: String): JsScriptExecutionResult {
        val decodedJson = runCatching {
            val trimmed = rawEvaluated.trim()
            if (trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
                JSONObject("{\"v\":$trimmed}").optString("v")
            } else {
                trimmed
            }
        }.getOrElse { rawEvaluated }

        val obj = runCatching { JSONObject(decodedJson) }.getOrNull()
            ?: return JsScriptExecutionResult(
                ok = false,
                errorMessage = "Unexpected script output."
            )

        val ok = obj.optBoolean("ok", false)
        val returnValue = obj.optString("returnValue")
        val errorMsg = obj.optString("error").takeIf { it.isNotBlank() }

        val logs = buildList {
            val arr = obj.optJSONArray("logs")
            if (arr != null) {
                for (i in 0 until arr.length()) add(arr.optString(i))
            }
        }

        val commands = buildList {
            val arr = obj.optJSONArray("commands")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val cmd = arr.optJSONObject(i) ?: continue
                    val type = cmd.optString("type")
                    when (type) {
                        "addButton" -> {
                            val btnObj = cmd.optJSONObject("payload") ?: continue
                            val parsed = parseScriptUiButtonObject(btnObj, fallbackScriptId = scriptId)
                                .copy(isRuntimeDynamic = true)
                            add(JsScriptCommand.AddUiButton(parsed))
                        }
                        "removeButton" -> {
                            val id = cmd.optString("id").trim()
                            if (id.isNotBlank()) add(JsScriptCommand.RemoveUiButton(id))
                        }
                        "toast" -> {
                            val msg = cmd.optString("message").trim()
                            if (msg.isNotBlank()) add(JsScriptCommand.Toast(msg))
                        }
                        "showResult" -> {
                            val title = cmd.optString("title").trim().ifBlank { "Script Output" }
                            val content = cmd.optString("content")
                            add(JsScriptCommand.ShowResult(title, content))
                        }
                        "copy" -> {
                            val text = cmd.optString("text")
                            if (text.isNotBlank()) add(JsScriptCommand.CopyToClipboard(text))
                        }
                        "navigate" -> {
                            val tab = cmd.optString("tab").trim()
                            if (tab.isNotBlank()) add(JsScriptCommand.NavigateTab(tab))
                        }
                        "askAi" -> {
                            val prompt = cmd.optString("prompt").trim()
                            if (prompt.isNotBlank()) add(JsScriptCommand.AskAi(prompt))
                        }
                        "createReminder" -> {
                            val title = cmd.optString("title").trim()
                            if (title.isNotBlank()) {
                                add(
                                    JsScriptCommand.CreateReminder(
                                        title = title,
                                        dateIso = cmd.optString("date", "TODAY"),
                                        time24h = cmd.optString("time", "09:00")
                                    )
                                )
                            }
                        }
                        "remember" -> {
                            val title = cmd.optString("title").trim()
                            val content = cmd.optString("content").trim()
                            if (title.isNotBlank() || content.isNotBlank()) {
                                add(JsScriptCommand.RememberFact(title.ifBlank { "Script Note" }, content.ifBlank { title }))
                            }
                        }
                        "toggleSetting" -> {
                            val key = cmd.optString("key").trim()
                            if (key.isNotBlank()) {
                                add(JsScriptCommand.ToggleSetting(key, cmd.optBoolean("enabled", true)))
                            }
                        }
                    }
                }
            }
        }

        val updatedStorage = obj.optJSONObject("storage")?.toString()

        return JsScriptExecutionResult(
            ok = ok,
            returnValue = returnValue,
            consoleLines = logs,
            commands = commands,
            updatedStorageJson = updatedStorage,
            errorMessage = errorMsg
        )
    }

    companion object {
        private val BOOTSTRAP_JS = """
            (function() {
              if (window.__ecourtsRunScript) return "ready";

              function tokenizePath(path) {
                var tokens = [];
                var buf = "";
                for (var i = 0; i < path.length; i++) {
                  var ch = path.charAt(i);
                  if (ch === '.') {
                    if (buf) { tokens.push(buf); buf = ""; }
                  } else if (ch === '[') {
                    if (buf) { tokens.push(buf); buf = ""; }
                    var close = path.indexOf(']', i + 1);
                    if (close > i + 1) {
                      tokens.push(path.substring(i + 1, close).trim().replace(/^['"]|['"]$/g, ''));
                      i = close;
                    }
                  } else {
                    buf += ch;
                  }
                }
                if (buf) tokens.push(buf);
                return tokens;
              }

              function resolvePath(root, path) {
                var tokens = tokenizePath(path);
                var current = [root];
                for (var t = 0; t < tokens.length; t++) {
                  var tok = tokens[t];
                  var next = [];
                  for (var c = 0; c < current.length; c++) {
                    var node = current[c];
                    if (node == null) continue;
                    if (tok === '*') {
                      if (Array.isArray(node)) {
                        for (var a = 0; a < node.length; a++) next.push(node[a]);
                      } else if (typeof node === 'object') {
                        Object.keys(node).forEach(function(k) { next.push(node[k]); });
                      }
                    } else if (/^\d+$/.test(tok)) {
                      var idx = parseInt(tok, 10);
                      if (Array.isArray(node) && idx >= 0 && idx < node.length) next.push(node[idx]);
                    } else if (Array.isArray(node)) {
                      for (var j = 0; j < node.length; j++) {
                        if (node[j] && typeof node[j] === 'object' && tok in node[j]) next.push(node[j][tok]);
                      }
                    } else if (typeof node === 'object' && tok in node) {
                      next.push(node[tok]);
                    }
                  }
                  current = next;
                }
                return current;
              }

              function selectFromScreen(screenData, rawSelector) {
                var sel = String(rawSelector || "").trim();
                if (!sel) return [];
                var visibleText = String(screenData.visibleText || "");
                var elements = Array.isArray(screenData.elements) ? screenData.elements : [];

                if (/^regex:/i.test(sel)) {
                  try {
                    var re = new RegExp(sel.slice(6).trim(), "g");
                    var out = [];
                    var m;
                    while ((m = re.exec(visibleText)) !== null && out.length < 100) {
                      out.push(m[1] || m[0]);
                      if (m.index === re.lastIndex) re.lastIndex++;
                    }
                    return Array.from(new Set(out));
                  } catch (e) { return []; }
                }
                if (sel.charAt(0) === '/' && sel.lastIndexOf('/') > 0) {
                  try {
                    var last = sel.lastIndexOf('/');
                    var pat = sel.slice(1, last);
                    var flg = sel.slice(last + 1);
                    if (flg.indexOf('g') === -1) flg += 'g';
                    var re2 = new RegExp(pat, flg);
                    var out2 = [];
                    var m2;
                    while ((m2 = re2.exec(visibleText)) !== null && out2.length < 100) {
                      out2.push(m2[1] || m2[0]);
                      if (m2.index === re2.lastIndex) re2.lastIndex++;
                    }
                    return Array.from(new Set(out2));
                  } catch (e) { return []; }
                }
                if (sel.charAt(0) === '#') {
                  var idTarget = sel.slice(1).toLowerCase();
                  return elements.filter(function(el) {
                    return String(el.id || "").toLowerCase() === idTarget;
                  }).map(function(el) { return el.value; }).filter(Boolean);
                }
                if (/^@label:/i.test(sel)) {
                  var lbl = sel.slice(7).trim().toLowerCase();
                  return elements.filter(function(el) {
                    return String(el.label || "").toLowerCase().indexOf(lbl) !== -1;
                  }).map(function(el) { return el.value; }).filter(Boolean);
                }
                if (/^@section:/i.test(sel)) {
                  var sec = sel.slice(9).trim().toLowerCase();
                  return elements.filter(function(el) {
                    return String(el.section || "").toLowerCase().indexOf(sec) !== -1;
                  }).map(function(el) { return el.label + ": " + el.value; }).filter(Boolean);
                }
                var resolved = resolvePath(screenData, sel);
                if (resolved.length === 1 && sel.indexOf('[*]') === -1) {
                  return resolved[0];
                }
                return resolved.filter(function(x) { return x !== null && x !== undefined && x !== ""; });
              }

              window.__ecourtsRunScript = function(payloadJson) {
                var logs = [];
                var commands = [];
                var storageObj = {};
                try {
                  var payload = JSON.parse(payloadJson);
                  var screenData = payload.screen || {};
                  var triggerInfo = payload.trigger || {};
                  storageObj = (payload.storage && typeof payload.storage === 'object') ? payload.storage : {};

                  function formatArgs(args) {
                    return Array.prototype.slice.call(args).map(function(a) {
                      if (typeof a === 'object' && a !== null) {
                        try { return JSON.stringify(a); } catch (e) { return String(a); }
                      }
                      return String(a);
                    }).join(' ');
                  }

                  var sandboxConsole = {
                    log: function() { logs.push(formatArgs(arguments)); },
                    warn: function() { logs.push("[WARN] " + formatArgs(arguments)); },
                    error: function() { logs.push("[ERR] " + formatArgs(arguments)); }
                  };

                  var screenApi = {
                    getState: function() { return screenData; },
                    getText: function() { return String(screenData.visibleText || ""); },
                    getElements: function() { return Array.isArray(screenData.elements) ? screenData.elements : []; },
                    select: function(selector) { return selectFromScreen(screenData, selector); },
                    findText: function(pattern) {
                      if (pattern instanceof RegExp) {
                        var flags = pattern.flags.indexOf('g') === -1 ? pattern.flags + 'g' : pattern.flags;
                        return selectFromScreen(screenData, "/" + pattern.source + "/" + flags);
                      }
                      return selectFromScreen(screenData, "regex:" + String(pattern || ""));
                    }
                  };

                  var uiApi = {
                    addButton: function(cfg) {
                      if (cfg && typeof cfg === 'object') {
                        commands.push({ type: "addButton", payload: cfg });
                      }
                    },
                    removeButton: function(id) {
                      commands.push({ type: "removeButton", id: String(id || "") });
                    },
                    toast: function(msg) {
                      commands.push({ type: "toast", message: String(msg || "") });
                    },
                    alert: function(msg) {
                      commands.push({ type: "toast", message: String(msg || "") });
                    },
                    showResult: function(title, content) {
                      commands.push({
                        type: "showResult",
                        title: String(title || "Script Output"),
                        content: typeof content === 'object' ? JSON.stringify(content, null, 2) : String(content || "")
                      });
                    }
                  };

                  var clipboardApi = {
                    copy: function(text) {
                      commands.push({ type: "copy", text: String(text || "") });
                    }
                  };

                  var appApi = {
                    navigate: function(tab) { commands.push({ type: "navigate", tab: String(tab || "") }); },
                    askAi: function(prompt) { commands.push({ type: "askAi", prompt: String(prompt || "") }); },
                    createReminder: function(title, date, time) {
                      commands.push({
                        type: "createReminder",
                        title: String(title || ""),
                        date: String(date || "TODAY"),
                        time: String(time || "09:00")
                      });
                    },
                    remember: function(title, content) {
                      commands.push({ type: "remember", title: String(title || ""), content: String(content || "") });
                    },
                    toggleSetting: function(key, enabled) {
                      commands.push({ type: "toggleSetting", key: String(key || ""), enabled: Boolean(enabled) });
                    }
                  };

                  var storageApi = {
                    get: function(key, fallback) { return (key in storageObj) ? storageObj[key] : fallback; },
                    set: function(key, val) { storageObj[String(key)] = val; },
                    remove: function(key) { delete storageObj[String(key)]; },
                    all: function() { return Object.assign({}, storageObj); }
                  };

                  var fn = new Function(
                    "screen", "ui", "clipboard", "app", "storage", "console", "trigger",
                    "'use strict';\n" + String(payload.code || "")
                  );
                  var result = fn(screenApi, uiApi, clipboardApi, appApi, storageApi, sandboxConsole, triggerInfo);
                  var retStr = "";
                  if (result !== undefined && result !== null) {
                    retStr = (typeof result === 'object') ? JSON.stringify(result) : String(result);
                  }
                  return JSON.stringify({
                    ok: true,
                    returnValue: retStr,
                    logs: logs.slice(0, 60),
                    commands: commands.slice(0, 30),
                    storage: storageObj
                  });
                } catch (err) {
                  return JSON.stringify({
                    ok: false,
                    error: String(err && err.message ? err.message : err),
                    logs: logs.slice(0, 60),
                    commands: commands.slice(0, 30),
                    storage: storageObj
                  });
                }
              };
              return "ready";
            })();
        """.trimIndent()
    }
}
