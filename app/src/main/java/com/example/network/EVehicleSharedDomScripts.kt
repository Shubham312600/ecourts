package com.example.network

/**
 * Shared JavaScript helpers injected into BOTH the headless [EVehicleLiveBridge]
 * and the visible [com.example.ui.screens.InteractiveVehiclePortalDialog] WebViews.
 *
 * Guarantees that XHR/fetch interception, alert capture, calendar-safe challan table/card
 * parsing, and key-value extraction work identically across every official government portal
 * (Parivahan e-Challan, eCourts Virtual Traffic Court, Vahan RC, PUCC, Sarathi DL).
 */
object EVehicleSharedDomScripts {

    /**
     * Installs non-blocking XMLHttpRequest, window.fetch, and window.alert hooks so
     * live AJAX JSON/HTML responses and portal alert popups are reliably captured.
     * Exposes `__evClearInterceptedPayloads()` and `__evClearLastAlert()` so every new
     * submission starts with a clean slate (never reading stale page-load responses).
     */
    val XHR_INTERCEPTOR_JS: String = """
        (function() {
          if (!window.__evInterceptedPayloads) {
            window.__evInterceptedPayloads = [];
          }
          if (typeof window.__evLastAlert === 'undefined') {
            window.__evLastAlert = '';
          }
          window.__evClearInterceptedPayloads = function() {
            window.__evInterceptedPayloads = [];
          };
          window.__evClearLastAlert = function() {
            window.__evLastAlert = '';
          };
          if (window.__evXhrInstalled) return 'already';
          window.__evXhrInstalled = true;

          function shouldCapture(txt, url) {
            if (!txt || txt.length < 4 || txt.length > 260000) return false;
            var lowUrl = (url || '').toLowerCase();
            if (/\.(css|js|png|jpg|jpeg|gif|svg|woff|woff2|ttf|ico)(\?|$)/.test(lowUrl)) return false;
            var trimmed = txt.trim();
            var looksJson = trimmed.charAt(0) === '{' || trimmed.charAt(0) === '[';
            var low = trimmed.toLowerCase();
            var looksHtml = low.indexOf('<tr') >= 0 || low.indexOf('<table') >= 0 || low.indexOf('<div') >= 0;
            if (looksJson) {
              return /challan|offence|offense|fine|amount|regn|rc_no|vehicle|pucc|owner|maker|dlno|licence|license|captcha|status|message|error|result|data|cnr|notice|court|otp|chassis|engine|record/i.test(trimmed);
            }
            if (looksHtml) {
              return /challan|cnr|proposed\s*fine|offence|offense|party\s*name|violator|accused|no\s*record|not\s*found|invalid\s*captcha|rc_no|regn|pucc|valid\s*upto|owner\s*name|maker/i.test(trimmed);
            }
            return false;
          }

          function pushPayload(txt, url) {
            try {
              if (shouldCapture(txt, url)) {
                window.__evInterceptedPayloads.push(txt);
                if (window.__evInterceptedPayloads.length > 25) {
                  window.__evInterceptedPayloads.shift();
                }
              }
            } catch (e) {}
          }

          var origOpen = XMLHttpRequest.prototype.open;
          var origSend = XMLHttpRequest.prototype.send;
          XMLHttpRequest.prototype.open = function(method, url) {
            this.__evUrl = url || '';
            return origOpen.apply(this, arguments);
          };
          XMLHttpRequest.prototype.send = function() {
            this.addEventListener('load', function() {
              try {
                pushPayload(this.responseText || '', this.__evUrl || '');
              } catch (e) {}
            });
            return origSend.apply(this, arguments);
          };

          if (window.fetch) {
            var origFetch = window.fetch;
            window.fetch = function() {
              var reqUrl = '';
              try {
                var firstArg = arguments[0];
                reqUrl = typeof firstArg === 'string' ? firstArg : (firstArg && firstArg.url ? firstArg.url : '');
              } catch (e) {}
              return origFetch.apply(this, arguments).then(function(resp) {
                try {
                  resp.clone().text().then(function(txt) {
                    pushPayload(txt, reqUrl);
                  }).catch(function(){});
                } catch (e) {}
                return resp;
              });
            };
          }
          return 'installed';
        })();
    """.trimIndent()

    /**
     * Inline DOM helper functions shared by all [EVehicleLiveBridge] scripts and
     * [INTERACTIVE_EXTRACT_JS].
     *
     * Provides:
     * - `__evIsVisible(el)`
     * - `__evFindVisible(selectors)`
     * - `__evFindVisibleInputs(rootEl?)`
     * - `__evSetInputValue(el, val)`
     * - `__evFindCaptchaEl(rootEl?)`
     * - `__evCaptureCaptchaNonDestructive(el)`
     * - `__evIsCalendarTable(tbl)`
     * - `__evExtractChallanRows()` -> returns `[{ headers: [...], cells: [...] }]` (tables + cards + single-challan views)
     * - `__evExtractKeyValues()` -> returns `{ "Label": "Value" }` (tables + dl + PrimeFaces + Bootstrap + Label: Value)
     * - `__evCollectErrorBannerText()`
     * - `__evGetInterceptedPayloads()`
     * - `__evClearInterceptedPayloads()`
     */
    val DOM_HELPER_JS: String = """
        function __evIsVisible(el) {
          if (!el) return false;
          try {
            var s = window.getComputedStyle(el);
            if (!s || s.display === 'none' || s.visibility === 'hidden' || parseFloat(s.opacity) === 0) return false;
            var r = el.getBoundingClientRect();
            return r.width > 1 && r.height > 1;
          } catch (e) { return false; }
        }

        function __evFindVisible(selectors, root) {
          var scope = root || document;
          for (var i = 0; i < selectors.length; i++) {
            try {
              var list = scope.querySelectorAll(selectors[i]);
              for (var j = 0; j < list.length; j++) {
                if (__evIsVisible(list[j])) return list[j];
              }
            } catch (e) {}
          }
          return null;
        }

        function __evFindVisibleInputs(root) {
          var scope = root || document;
          var list = scope.querySelectorAll('input:not([type="hidden"]):not([type="radio"]):not([type="checkbox"]):not([type="submit"]):not([type="button"]):not([type="reset"]):not([type="file"])');
          var out = [];
          for (var i = 0; i < list.length; i++) {
            if (__evIsVisible(list[i]) && !list[i].disabled && !list[i].readOnly) {
              out.push(list[i]);
            }
          }
          return out;
        }

        function __evSetInputValue(el, val) {
          if (!el) return false;
          try {
            el.focus();
            var proto = el.tagName === 'SELECT'
              ? window.HTMLSelectElement.prototype
              : (el.tagName === 'TEXTAREA' ? window.HTMLTextAreaElement.prototype : window.HTMLInputElement.prototype);
            var desc = Object.getOwnPropertyDescriptor(proto, 'value');
            if (desc && desc.set) {
              desc.set.call(el, val);
            } else {
              el.value = val;
            }
            el.dispatchEvent(new Event('input', { bubbles: true }));
            el.dispatchEvent(new Event('change', { bubbles: true }));
            el.dispatchEvent(new KeyboardEvent('keyup', { bubbles: true, key: 'a' }));
            el.dispatchEvent(new Event('blur', { bubbles: true }));
            return true;
          } catch (e) {
            try { el.value = val; return true; } catch (e2) { return false; }
          }
        }

        function __evIsIgnoredCaptchaImg(el, isExplicitCaptchaMatch) {
          if (!el) return true;
          try {
            if (el.closest('header, footer, nav, aside, .navbar, .header, .footer, .site-header, .site-footer, .brand, .logo, .emblem')) {
              return true;
            }
          } catch (_cl) {}
          var parentMeta = (el.parentElement ? ((el.parentElement.id || '') + ' ' + (el.parentElement.className || '')) : '');
          var meta = ((el.id || '') + ' ' + (el.name || '') + ' ' + (el.className || '') + ' ' + (el.alt || '') + ' ' + (el.title || '') + ' ' + (el.src || '') + ' ' + parentMeta).toLowerCase();
          if (/(refresh|reload|audio|sound|speaker|play|voice|hear|logo|emblem|ashoka|satyamev|digital[\s_-]*india|digitalindia|di[\s_-]*logo|\/di\.(png|jpg|gif)|tricolor|nic[\s_-]*logo|ecourt|ministry|morth|parivahan[\s_-]*logo|favicon|arrow|close|spinner|loader|loading|btn_|button|header|footer|banner|flag|icon|badge|qr|seal|stamp|avatar|profile|social|facebook|twitter|youtube|g20|azadi|amrit|swachh|mygov)/.test(meta)) {
            return true;
          }
          var srcLow = (el.src || '').toLowerCase();
          if (!isExplicitCaptchaMatch && /\.svg(\?|$)/.test(srcLow)) {
            return true;
          }
          try {
            var r = el.getBoundingClientRect();
            if (r.width < 52 || r.height < 18 || r.width > 460 || r.height > 180) return true;
            if (el.tagName === 'IMG' && el.complete && el.naturalWidth > 0) {
              if (el.naturalWidth < 48 || el.naturalHeight < 16) return true;
              var natRatio = el.naturalWidth / Math.max(1, el.naturalHeight);
              // Real government CAPTCHAs are wide horizontal rectangles (typically 2.2:1 to 4.5:1);
              // reject square/circular logos & icons (like Digital India ~1:1 icon)!
              if (!isExplicitCaptchaMatch && natRatio < 1.45) return true;
              if (isExplicitCaptchaMatch && natRatio < 1.15) return true;
            }
            var boxRatio = r.width / Math.max(1, r.height);
            if (!isExplicitCaptchaMatch && boxRatio < 1.40) return true;
          } catch (e) { return true; }
          return false;
        }

        function __evFindCaptchaInScope(scope, allowGenericFallback) {
          if (!scope) return null;
          var selectors = [
            'img#captcha_image',
            'img[src*="securimage_show" i]',
            'img[src*="securimage" i]',
            'img[id*="captcha" i]',
            'img[name*="captcha" i]',
            'img[src*="captcha" i]',
            'img[alt*="captcha" i]',
            'img[class*="captcha" i]',
            'img[id*="capimg" i]',
            'img[id*="imgcap" i]',
            'img[src*="cap_img" i]',
            'img[src*="getcaptcha" i]',
            'img[src*="verifycode" i]',
            'img[src*="vercode" i]',
            'img[src*="jcaptcha" i]',
            'canvas[id*="captcha" i]',
            'canvas[class*="captcha" i]',
            'svg[id*="captcha" i]',
            'svg[class*="captcha" i]'
          ];
          for (var s = 0; s < selectors.length; s++) {
            try {
              var list = scope.querySelectorAll(selectors[s]);
              for (var j = 0; j < list.length; j++) {
                var el = list[j];
                if (!__evIsVisible(el)) continue;
                if (el.tagName === 'IMG' && __evIsIgnoredCaptchaImg(el, true)) continue;
                var r = el.getBoundingClientRect();
                if (r.width >= 52 && r.height >= 18) return el;
              }
            } catch (e) {}
          }
          // Generic fallback ONLY inside a tight form/row container directly enclosing a CAPTCHA input!
          // NEVER run generic <img> scan across document (prevents capturing Digital India / NIC logos).
          if (allowGenericFallback && scope !== document && scope !== document.body && scope !== document.documentElement) {
            try {
              var imgs = scope.querySelectorAll('img, canvas');
              for (var i = 0; i < imgs.length; i++) {
                var img = imgs[i];
                if (!__evIsVisible(img)) continue;
                if (img.tagName === 'IMG' && __evIsIgnoredCaptchaImg(img, false)) continue;
                var rr = img.getBoundingClientRect();
                if (rr.width >= 70 && rr.width <= 380 && rr.height >= 22 && rr.height <= 120 && (rr.width / Math.max(1, rr.height)) >= 1.45) {
                  return img;
                }
              }
            } catch (e) {}
          }
          return null;
        }

        function __evFindCaptchaEl(root) {
          var scope = root || document;
          // Priority 1: Search inside the same form/container as a visible CAPTCHA input
          var capIn = __evFindVisible([
            'input[id*="fcaptcha" i]', 'input[name*="fcaptcha" i]',
            'input[id*="captcha" i]', 'input[name*="captcha" i]',
            'input[placeholder*="captcha" i]', 'input[placeholder*="verification" i]',
            'input[id*="txt_ALPHA_NUMERIC" i]', 'input[id*="captchacode" i]'
          ], scope);
          if (capIn) {
            var containers = [
              capIn.closest('.form-group'),
              capIn.closest('.row'),
              capIn.closest('form'),
              capIn.closest('.tab-pane'),
              capIn.closest('.card'),
              capIn.parentElement ? capIn.parentElement.parentElement : null
            ];
            for (var c = 0; c < containers.length; c++) {
              if (!containers[c]) continue;
              var foundInBox = __evFindCaptchaInScope(containers[c], true);
              if (foundInBox) return foundInBox;
            }
          }
          // Priority 2: Explicit CAPTCHA selector match ONLY across the requested scope (NO generic img fallback!)
          var scoped = __evFindCaptchaInScope(scope, false);
          if (scoped) return scoped;

          // Priority 3: Inline text/code CAPTCHA element (some state portals render styled span/div text)
          var textCap = __evFindVisible([
            '#captcha_code', '#captchacode', '.captcha-text', '.captcha_code',
            'span[id*="captcha" i]', 'div[id*="captcha_code" i]'
          ], scope);
          if (textCap) {
            var txt = (textCap.innerText || textCap.textContent || '').replace(/\s+/g, ' ').trim();
            if (txt.length >= 4 && txt.length <= 14 && !/enter|refresh|invalid|please/i.test(txt)) {
              return textCap;
            }
          }
          return null;
        }

        function __evCaptureCaptchaNonDestructive(el) {
          var res = { dataUrl: '', rect: null };
          if (!el) return res;
          try {
            var r0 = el.getBoundingClientRect();
            if (r0.top < 0 || r0.bottom > (window.innerHeight || 2400) || r0.left < 0) {
              try { el.scrollIntoView({ block: 'center', inline: 'center' }); } catch (_s) {}
            }
            var r = el.getBoundingClientRect();
            // Viewport-relative coordinates match WebView.draw(canvas) directly
            res.rect = {
              x: Math.max(0, r.left),
              y: Math.max(0, r.top),
              w: r.width,
              h: r.height,
              dpr: window.devicePixelRatio || 1
            };
            if (el.tagName === 'CANVAS') {
              res.dataUrl = el.toDataURL('image/png') || '';
            } else if (el.tagName === 'IMG' && el.complete && el.naturalWidth > 10 && el.naturalHeight > 10) {
              var c = document.createElement('canvas');
              c.width = el.naturalWidth;
              c.height = el.naturalHeight;
              var ctx = c.getContext('2d');
              ctx.fillStyle = '#FFFFFF';
              ctx.fillRect(0, 0, c.width, c.height);
              ctx.drawImage(el, 0, 0);
              res.dataUrl = c.toDataURL('image/png') || '';
            } else if (el.tagName !== 'IMG' && el.tagName !== 'SVG') {
              var txt = (el.innerText || el.textContent || '').replace(/\s+/g, ' ').trim();
              if (txt.length >= 4 && txt.length <= 16) {
                var tc = document.createElement('canvas');
                tc.width = 260;
                tc.height = 76;
                var tctx = tc.getContext('2d');
                tctx.fillStyle = '#FFFFFF';
                tctx.fillRect(0, 0, tc.width, tc.height);
                tctx.fillStyle = '#0F172A';
                tctx.font = 'bold 34px monospace';
                tctx.textAlign = 'center';
                tctx.textBaseline = 'middle';
                tctx.fillText(txt, 130, 38);
                res.dataUrl = tc.toDataURL('image/png') || '';
              }
            }
          } catch (e) {}
          return res;
        }

        function __evHasMeaningfulChallanXhr(payloads) {
          if (!payloads || !payloads.length) return false;
          for (var i = 0; i < payloads.length; i++) {
            var p = String(payloads[i] || '').trim();
            if (p.length < 8) continue;
            var low = p.toLowerCase();
            // Positive challan data markers
            if (/(challan_no|challanno|challan_number|challanid|cnr_no|cino|fine_imposed|proposed_fine|offence_name|offense|violator|accused_name|party_name|challan_date|challan_list|results\s*\"\s*:\s*\[)/.test(low)) {
              return true;
            }
            // HTML table/card inside AJAX response
            if ((low.indexOf('<tr') !== -1 || low.indexOf('<table') !== -1) && /challan|cnr|fine|offen|violator|party|no\s*record|not\s*found/.test(low)) {
              return true;
            }
            // Definitive portal response messages (no record / invalid captcha / otp / chassis)
            if (/(challan\s*not\s*found|no\s*challan|no\s*record|record\s*not\s*found|no\s*case\s*found|no\s*data\s*found|no\s*pending\s*challan|invalid\s*captcha|wrong\s*captcha|captcha\s*mismatch|incorrect\s*captcha|enter\s*valid\s*captcha|enter\s*otp|verify\s*otp|mobile\s*otp|chassis|engine\s*no|invalid\s*vehicle)/.test(low)) {
              return true;
            }
          }
          return false;
        }

        function __evIsCalendarTable(tbl) {
          if (!tbl) return true;
          var cls = ((tbl.className || '') + ' ' + (tbl.id || '')).toLowerCase();
          var parentCls = (tbl.parentElement && ((tbl.parentElement.className || '') + ' ' + (tbl.parentElement.id || '')).toLowerCase()) || '';
          if (/datepicker|calendar|ui-datepicker|datetimepicker|flatpickr|pika|month|year-picker/.test(cls + ' ' + parentCls)) {
            return true;
          }
          var txt = (tbl.innerText || '').replace(/\s+/g, ' ').trim();
          if (/\b(su|sun)\s+(mo|mon)\s+(tu|tue)\s+(we|wed)\s+(th|thu)\s+(fr|fri)\s+(sa|sat)\b/i.test(txt)) {
            return true;
          }
          var thTexts = Array.from(tbl.querySelectorAll('th')).map(function(h) {
            return (h.innerText || '').trim().toLowerCase();
          });
          if (thTexts.length === 7 && thTexts.some(function(t){ return t === 'su' || t === 'sun' || t === 'mo' || t === 'mon'; })) {
            return true;
          }
          return false;
        }

        function __evExtractChallanRows() {
          var out = [];
          var seen = {};

          function pushRow(headers, cells) {
            var nonEmpty = cells.filter(function(c){ return c && c.trim().length > 0 && !/^(view|pay|print|receipt|proceed|select|action|click\s*here)$/i.test(c.trim()); });
            if (nonEmpty.length < 2) return;
            var joined = nonEmpty.join(' ');
            if (/^(\d{1,2}\s+){4,}\d{1,2}$/.test(joined.trim())) return;
            if (/no\s*record|no\s*challan|no\s*data|not\s*found/i.test(joined) && nonEmpty.length <= 2) return;
            var sig = joined.toLowerCase().slice(0, 140);
            if (seen[sig]) return;
            seen[sig] = true;
            out.push({ headers: headers, cells: cells });
          }

          // 1. Visible HTML tables (standard multi-row + vertical 2-col single-challan tables)
          var tables = Array.from(document.querySelectorAll('table'));
          for (var ti = 0; ti < tables.length; ti++) {
            var tbl = tables[ti];
            if (!__evIsVisible(tbl) || __evIsCalendarTable(tbl)) continue;
            var trs = Array.from(tbl.querySelectorAll('tr'));
            if (trs.length < 2) continue;

            var headers = [];
            var headerRowIndex = -1;
            for (var hi = 0; hi < Math.min(3, trs.length); hi++) {
              var ths = Array.from(trs[hi].querySelectorAll('th'));
              if (ths.length >= 2) {
                headers = ths.map(function(th){ return (th.innerText || '').replace(/\s+/g, ' ').trim(); });
                headerRowIndex = hi;
                break;
              }
            }
            if (headers.length === 0) {
              var firstTds = Array.from(trs[0].querySelectorAll('td'));
              if (firstTds.length >= 2) {
                var firstLine = firstTds.map(function(td){ return (td.innerText || '').toLowerCase(); }).join(' ');
                if (/challan|cnr|vehicle|rc|offen|fine|amount|status|date|party|violator|accused|court/.test(firstLine)) {
                  headers = firstTds.map(function(td){ return (td.innerText || '').replace(/\s+/g, ' ').trim(); });
                  headerRowIndex = 0;
                }
              }
            }

            var headerBlob = headers.join(' ').toLowerCase();
            var tblText = (tbl.innerText || '');
            var looksChallan = /challan|offen|fine|amount|status|vehicle|rc|cnr|court|violator|accused|party|date|notice|case\s*no|proposed/.test(headerBlob);
            var hasChallanPattern = /\b([A-Z]{2}\d{6,20}|[A-Z]{4}\d{10,16}|CHALLAN\s*NO|PROPOSED\s*FINE)\b/i.test(tblText);
            if (!looksChallan && !hasChallanPattern) continue;

            // Single-challan vertical key-value table (Virtual Court detail view)
            if (!looksChallan && trs.length >= 3) {
              var kvHeaders = [];
              var kvCells = [];
              for (var r2 = 0; r2 < trs.length; r2++) {
                var c2 = Array.from(trs[r2].querySelectorAll('th,td')).map(function(c){ return (c.innerText || '').replace(/\s+/g, ' ').trim(); });
                if (c2.length === 2 && c2[0].length > 1 && c2[0].length < 55 && c2[1].length > 0) {
                  kvHeaders.push(c2[0].replace(/:+$/, ''));
                  kvCells.push(c2[1]);
                } else if (c2.length === 4) {
                  if (c2[0] && c2[1]) { kvHeaders.push(c2[0].replace(/:+$/, '')); kvCells.push(c2[1]); }
                  if (c2[2] && c2[3]) { kvHeaders.push(c2[2].replace(/:+$/, '')); kvCells.push(c2[3]); }
                }
              }
              if (kvHeaders.length >= 3 && /challan|cnr|fine|offen|amount|vehicle|party|violator|accused/i.test(kvHeaders.join(' '))) {
                pushRow(kvHeaders, kvCells);
                continue;
              }
            }

            for (var r = headerRowIndex + 1; r < trs.length; r++) {
              if (!__evIsVisible(trs[r])) continue;
              var cells = Array.from(trs[r].querySelectorAll('td')).map(function(td){
                return (td.innerText || '').replace(/\s+/g, ' ').trim();
              });
              if (cells.length >= 2) {
                pushRow(headers, cells);
              }
            }
          }

          // 2. Virtual Court / Parivahan Card / Accordion / List-group challan blocks
          if (out.length === 0) {
            var cards = Array.from(document.querySelectorAll('#div_shown .card, #challan_list .card, #table-data .card, .challan-card, .challan_box, #div_shown .panel, #div_shown .list-group-item, .accordion-item'));
            for (var ci = 0; ci < cards.length; ci++) {
              var card = cards[ci];
              if (!__evIsVisible(card)) continue;
              var cText = (card.innerText || '').trim();
              if (cText.length < 20 || !/challan|cnr|fine|amount|offen|violator|accused|proposed/i.test(cText)) continue;
              var cHeaders = [];
              var cCells = [];
              var lines = cText.split(/\n+/).map(function(s){ return s.trim(); }).filter(Boolean);
              for (var li = 0; li < lines.length; li++) {
                var ln = lines[li];
                var m = ln.match(/^([A-Za-z0-9 .\/()_-]{2,42})\s*[:\-]\s*(.{1,220})$/);
                if (m) {
                  cHeaders.push(m[1].trim());
                  cCells.push(m[2].trim());
                } else if (li + 1 < lines.length && ln.length < 36 && /challan|cnr|date|fine|amount|offen|status|vehicle|party|name|court|place/i.test(ln)) {
                  cHeaders.push(ln);
                  cCells.push(lines[li + 1]);
                  li++;
                }
              }
              if (cHeaders.length >= 2) {
                pushRow(cHeaders, cCells);
              }
            }
          }

          return out;
        }

        function __evExtractKeyValues() {
          var map = {};
          function putPair(k, v) {
            var cleanK = String(k || '').replace(/[:*\s]+/g, ' ').trim();
            var cleanV = String(v || '').replace(/\s+/g, ' ').trim();
            if (!cleanK || cleanK.length < 2 || cleanK.length > 70) return;
            if (!cleanV || cleanV.length > 260) return;
            if (/^(captcha|enter|select|submit|reset|home|login|menu|note|disclaimer|copyright)/i.test(cleanK)) return;
            if (/^(select|please\s+select|--|n\/a)$/i.test(cleanV)) return;
            if (!map[cleanK] || map[cleanK].length < cleanV.length) {
              map[cleanK] = cleanV;
            }
          }

          var trs = Array.from(document.querySelectorAll('table tr'));
          for (var i = 0; i < trs.length; i++) {
            var tbl = trs[i].closest('table');
            if (!__evIsVisible(trs[i]) || __evIsCalendarTable(tbl)) continue;
            var cells = Array.from(trs[i].querySelectorAll('th,td')).map(function(c) {
              return (c.innerText || '').replace(/\s+/g, ' ').trim();
            });
            if (cells.length === 2) {
              putPair(cells[0], cells[1]);
            } else if (cells.length === 4) {
              putPair(cells[0], cells[1]);
              putPair(cells[2], cells[3]);
            } else if (cells.length === 6) {
              putPair(cells[0], cells[1]);
              putPair(cells[2], cells[3]);
              putPair(cells[4], cells[5]);
            }
          }

          var dts = Array.from(document.querySelectorAll('dl dt'));
          for (var d = 0; d < dts.length; d++) {
            if (!__evIsVisible(dts[d])) continue;
            var dd = dts[d].nextElementSibling;
            if (dd && dd.tagName === 'DD') {
              putPair(dts[d].innerText, dd.innerText);
            }
          }

          var rows = Array.from(document.querySelectorAll('.row, .form-group, .ui-g, .ui-grid-row, .detail-row, .list-group-item'));
          for (var ri = 0; ri < rows.length; ri++) {
            var row = rows[ri];
            if (!__evIsVisible(row)) continue;
            var kids = Array.from(row.children).filter(function(ch){ return __evIsVisible(ch); });
            if (kids.length === 2) {
              var kTxt = (kids[0].innerText || '').replace(/\s+/g, ' ').trim();
              var vTxt = (kids[1].innerText || '').replace(/\s+/g, ' ').trim();
              if (kTxt.length > 1 && kTxt.length < 55 && vTxt.length > 0 && vTxt.length < 180 && kTxt !== vTxt) {
                putPair(kTxt, vTxt);
              }
            } else if (kids.length === 4) {
              putPair(kids[0].innerText, kids[1].innerText);
              putPair(kids[2].innerText, kids[3].innerText);
            }
          }

          var bodyLines = ((document.body && document.body.innerText) || '').split(/\n+/);
          for (var b = 0; b < bodyLines.length; b++) {
            var line = bodyLines[b].trim();
            if (line.length < 5 || line.length > 220) continue;
            var m = line.match(/^([A-Za-z][A-Za-z0-9 .\/()_-]{2,42})\s*:\s*(.{1,160})$/);
            if (m) {
              putPair(m[1], m[2]);
            }
          }

          return map;
        }

        function __evCollectErrorBannerText() {
          var parts = [];
          if (window.__evLastAlert && String(window.__evLastAlert).trim().length > 0) {
            parts.push(String(window.__evLastAlert).trim());
          }
          var sel = '.alert-danger, .alert-warning, .alert-info, .error, .error-msg, .err-msg, .text-danger, #error_msg, #err_msg, #errorMessage, #errMsg, .ui-messages-error, .ui-messages-warn, .ui-growl-message, .swal2-html-container, .swal2-title, .sweet-alert p, .modal.show .modal-body, .toast-message, [role="alert"]';
          var nodes = document.querySelectorAll(sel);
          for (var i = 0; i < nodes.length; i++) {
            if (!__evIsVisible(nodes[i])) continue;
            var t = (nodes[i].innerText || '').replace(/\s+/g, ' ').trim();
            if (t.length >= 4 && t.length <= 280 && parts.indexOf(t) === -1) {
              parts.push(t);
            }
          }
          return parts.join(' | ');
        }

        function __evGetInterceptedPayloads() {
          return (window.__evInterceptedPayloads || []).slice(-15);
        }

        function __evClearInterceptedPayloads() {
          window.__evInterceptedPayloads = [];
          window.__evLastAlert = '';
        }
    """.trimIndent()

    /**
     * One-shot page extraction script invoked by the visible Interactive Govt Portal
     * when the user taps "Extract & Sync to App".
     */
    val INTERACTIVE_EXTRACT_JS: String = """
        (function() {
          try {
            $DOM_HELPER_JS
            var rows = __evExtractChallanRows();
            var fields = __evExtractKeyValues();
            var errors = __evCollectErrorBannerText();
            var xhrs = __evGetInterceptedPayloads();
            var body = ((document.body && document.body.innerText) || '').slice(0, 14000);
            return JSON.stringify({
              ok: true,
              url: String(window.location.href || ''),
              rows: rows,
              fields: fields,
              errorText: errors,
              xhrPayloads: xhrs,
              bodyText: body
            });
          } catch (e) {
            return JSON.stringify({ ok: false, error: String(e) });
          }
        })();
    """.trimIndent()

    /**
     * Gentle auto-fill script for the visible Interactive Govt Portal so the user doesn't
     * have to re-type their vehicle registration number or chassis last 5.
     */
    fun buildInteractiveAutoFillScript(
        plate: String,
        chassisLast5: String,
        dlNumber: String,
        dlDob: String,
        stateHint: String
    ): String {
        val safePlate = plate.replace("\\", "\\\\").replace("'", "\\'")
        val safeChassis = chassisLast5.replace("\\", "\\\\").replace("'", "\\'")
        val safeDl = dlNumber.replace("\\", "\\\\").replace("'", "\\'")
        val safeDob = dlDob.replace("\\", "\\\\").replace("'", "\\'")
        val safeState = stateHint.replace("\\", "\\\\").replace("'", "\\'")
        return """
            (function() {
              try {
                $DOM_HELPER_JS
                var filled = [];
                var plate = '$safePlate';
                var chassis = '$safeChassis';
                var dl = '$safeDl';
                var dob = '$safeDob';
                var stateHint = '$safeState';

                if (stateHint) {
                  var stateSel = __evFindVisible(['#fstate_code', 'select[name*="state" i]', 'select[id*="state" i]'])
                    || document.querySelector('#fstate_code, select[name*="state" i], select[id*="state" i]');
                  if (stateSel && stateSel.options) {
                    var opts = Array.from(stateSel.options);
                    var want = stateHint.toLowerCase();
                    var match = opts.find(function(o){
                      var t = (o.text || '').toLowerCase();
                      return t.indexOf(want) >= 0 && t.indexOf('traffic') >= 0;
                    }) || opts.find(function(o){
                      return (o.text || '').toLowerCase().indexOf(want) >= 0;
                    });
                    if (match && stateSel.value !== match.value) {
                      __evSetInputValue(stateSel, match.value);
                      if (window.jQuery) {
                        try { window.jQuery(stateSel).val(match.value).trigger('change'); } catch (_jq) {}
                      }
                      filled.push('state');
                    }
                  }
                }

                var inputs = __evFindVisibleInputs();
                if (plate) {
                  var regInp = inputs.find(function(i) {
                    var m = ((i.id || '') + ' ' + (i.name || '') + ' ' + (i.placeholder || '')).toLowerCase();
                    return /vehicle|regn|reg_no|rc_no|veh_no|registration/.test(m) && !/captcha|chassis|engine|otp|mobile/.test(m);
                  });
                  if (regInp && !(regInp.value || '').trim()) {
                    __evSetInputValue(regInp, plate);
                    filled.push('plate');
                  }
                }
                if (chassis) {
                  var chInp = inputs.find(function(i) {
                    var m = ((i.id || '') + ' ' + (i.name || '') + ' ' + (i.placeholder || '')).toLowerCase();
                    return /chassis|engine|chasi/.test(m);
                  });
                  if (chInp && !(chInp.value || '').trim()) {
                    __evSetInputValue(chInp, chassis);
                    filled.push('chassis');
                  }
                }
                if (dl) {
                  var dlInp = inputs.find(function(i) {
                    var m = ((i.id || '') + ' ' + (i.name || '') + ' ' + (i.placeholder || '')).toLowerCase();
                    return /dlno|dl_no|licen/.test(m);
                  });
                  if (dlInp && !(dlInp.value || '').trim()) {
                    __evSetInputValue(dlInp, dl);
                    filled.push('dl');
                  }
                }
                if (dob) {
                  var dobInp = inputs.find(function(i) {
                    var m = ((i.id || '') + ' ' + (i.name || '') + ' ' + (i.placeholder || '')).toLowerCase();
                    return /dob|birth/.test(m);
                  });
                  if (dobInp && !(dobInp.value || '').trim()) {
                    __evSetInputValue(dobInp, dob);
                    filled.push('dob');
                  }
                }
                return JSON.stringify({ filled: filled });
              } catch (e) {
                return JSON.stringify({ error: String(e) });
              }
            })();
        """.trimIndent()
    }
}
