package com.example.network

/**
 * Shared JavaScript helpers for both the headless EVehicleLiveBridge and the
 * InteractiveVehiclePortalSheet. Includes a non-intrusive XHR/fetch interceptor
 * that captures official Parivahan / Vahan / Virtual Court AJAX JSON responses
 * alongside live DOM table & Bootstrap card extraction.
 */
object EVehicleSharedDomScripts {

    val XHR_INTERCEPTOR_JS: String = """
        (function() {
            if (window.__evXhrHookInstalled) return;
            window.__evXhrHookInstalled = true;
            window.__evInterceptedPayloads = window.__evInterceptedPayloads || [];
            function __evPushPayload(txt) {
                try {
                    if (!txt || typeof txt !== 'string') return;
                    var trimmed = txt.trim();
                    if (trimmed.length < 16 || trimmed.length > 260000) return;
                    if (trimmed[0] !== '{' && trimmed[0] !== '[') return;
                    if (!/challan|violator|accused|rc_no|regn|owner|pucc|offence|amount|cnr|case_no|dl_no/i.test(trimmed)) return;
                    window.__evInterceptedPayloads.push(trimmed);
                    if (window.__evInterceptedPayloads.length > 12) {
                        window.__evInterceptedPayloads.shift();
                    }
                } catch (e) {}
            }
            try {
                var origOpen = XMLHttpRequest.prototype.open;
                var origSend = XMLHttpRequest.prototype.send;
                XMLHttpRequest.prototype.open = function(method, url) {
                    this.__evReqUrl = url || '';
                    return origOpen.apply(this, arguments);
                };
                XMLHttpRequest.prototype.send = function() {
                    this.addEventListener('load', function() {
                        try {
                            if (this.responseType === '' || this.responseType === 'text') {
                                __evPushPayload(this.responseText);
                            }
                        } catch (e) {}
                    });
                    return origSend.apply(this, arguments);
                };
            } catch (e) {}
            try {
                if (window.fetch) {
                    var origFetch = window.fetch;
                    window.fetch = function() {
                        return origFetch.apply(this, arguments).then(function(resp) {
                            try {
                                resp.clone().text().then(__evPushPayload).catch(function(){});
                            } catch (e) {}
                            return resp;
                        });
                    };
                }
            } catch (e) {}
        })();
    """.trimIndent()

    val DOM_HELPER_JS: String = """
        $XHR_INTERCEPTOR_JS
        function __evIsVisible(el) {
            if (!el) return false;
            try {
                var st = window.getComputedStyle(el);
                if (!st || st.display === 'none' || st.visibility === 'hidden' || st.opacity === '0') return false;
                var cur = el;
                while (cur && cur !== document.body) {
                    var cst = window.getComputedStyle(cur);
                    if (cst && (cst.display === 'none' || cst.visibility === 'hidden')) return false;
                    if (cur.classList && cur.classList.contains('tab-pane') && !cur.classList.contains('active') && !cur.classList.contains('show')) {
                        return false;
                    }
                    cur = cur.parentElement;
                }
                var r = el.getBoundingClientRect();
                return (r.width > 1 && r.height > 1) || el.offsetParent !== null;
            } catch (e) {
                return true;
            }
        }
        function __evFindVisible(selectors) {
            for (var i = 0; i < selectors.length; i++) {
                var list = document.querySelectorAll(selectors[i]);
                for (var j = 0; j < list.length; j++) {
                    var el = list[j];
                    if (el.disabled || el.type === 'hidden') continue;
                    if (__evIsVisible(el)) return el;
                }
            }
            return null;
        }
        function __evFindVisibleInputs() {
            var all = document.querySelectorAll('input[type="text"], input[type="search"], input:not([type])');
            var out = [];
            for (var i = 0; i < all.length; i++) {
                var el = all[i];
                if (el.disabled || el.readOnly) continue;
                if (__evIsVisible(el)) out.push(el);
            }
            return out;
        }
        function __evFindCaptchaEl() {
            var selectors = [
                'img#captcha_image', 'img#captchaImg', 'img#capimg', 'img#captcha',
                'img[id*="captcha" i]', 'img[id*="capimg" i]', 'img[id*="cap_img" i]',
                'img[src*="captcha" i]', 'img[src*="securimage" i]', 'img[src*="jcaptcha" i]',
                'img[src*="simplecaptcha" i]', 'img[src*="stickyImg" i]', 'img[src*="DispplayCaptcha" i]',
                'img[alt*="captcha" i]', 'img[class*="captcha" i]',
                'canvas[id*="captcha" i]', 'canvas[class*="captcha" i]', 'canvas[id*="cap" i]'
            ];
            for (var i = 0; i < selectors.length; i++) {
                var nodes = document.querySelectorAll(selectors[i]);
                for (var j = 0; j < nodes.length; j++) {
                    var el = nodes[j];
                    if (!__evIsVisible(el)) continue;
                    var rect = el.getBoundingClientRect ? el.getBoundingClientRect() : { width: 0, height: 0 };
                    if (el.tagName === 'CANVAS' && el.width > 20 && el.height > 10) return el;
                    if (el.tagName === 'IMG' && (el.naturalWidth > 20 || rect.width > 20)) return el;
                }
            }
            var capInput = __evFindVisible(['input[id*="captcha" i]', 'input[name*="captcha" i]', 'input[id*="txt_ALPHA_NUMERIC" i]', 'input[placeholder*="captcha" i]', 'input[placeholder*="verification" i]']);
            if (capInput) {
                var box = capInput.closest('form, .form-group, .row, tr, div') || document.body;
                var imgs = box.querySelectorAll('img');
                for (var k = 0; k < imgs.length; k++) {
                    var im = imgs[k];
                    if (!__evIsVisible(im)) continue;
                    var iw = im.naturalWidth || im.width || 0;
                    var ih = im.naturalHeight || im.height || 0;
                    if (iw >= 50 && iw <= 420 && ih >= 20 && ih <= 160) return im;
                }
            }
            return null;
        }
        function __evCaptureCaptchaNonDestructive(el) {
            if (!el) return { dataUrl: '', rect: null };
            try { if (el.scrollIntoView) el.scrollIntoView({ block: 'center', inline: 'center' }); } catch (e) {}
            var r = el.getBoundingClientRect ? el.getBoundingClientRect() : { left: 0, top: 0, width: 0, height: 0 };
            var rectObj = {
                x: Math.max(0, r.left),
                y: Math.max(0, r.top),
                w: Math.max(0, r.width),
                h: Math.max(0, r.height),
                dpr: window.devicePixelRatio || 1
            };
            var dataUrl = '';
            try {
                if (el.tagName === 'CANVAS') {
                    dataUrl = el.toDataURL('image/png');
                } else {
                    var w = el.naturalWidth || Math.round(r.width) || 180;
                    var h = el.naturalHeight || Math.round(r.height) || 55;
                    if (w > 15 && h > 10) {
                        var c = document.createElement('canvas');
                        c.width = w;
                        c.height = h;
                        var ctx = c.getContext('2d');
                        ctx.fillStyle = '#FFFFFF';
                        ctx.fillRect(0, 0, w, h);
                        ctx.drawImage(el, 0, 0, w, h);
                        var url = c.toDataURL('image/png');
                        if (url && url.length > 120) dataUrl = url;
                    }
                }
            } catch (taintErr) {
                dataUrl = '';
            }
            return { dataUrl: dataUrl, rect: rectObj };
        }
        function __evSetInputValue(el, val) {
            if (!el) return;
            try {
                el.focus();
                var proto = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value');
                if (proto && proto.set) proto.set.call(el, val);
                else el.value = val;
                el.dispatchEvent(new Event('input', { bubbles: true }));
                el.dispatchEvent(new Event('change', { bubbles: true }));
                el.dispatchEvent(new KeyboardEvent('keyup', { bubbles: true }));
                el.blur();
            } catch (e) { el.value = val; }
        }
        function __evCollectErrorBannerText() {
            var selectors = [
                '.ui-messages-error-detail', '.ui-messages-error-summary', '.ui-messages-warn-detail',
                '.ui-growl-message', '.alert-danger', '.alert-warning', '.toast-message',
                '.swal2-html-container', '.swal-text', '.error-msg', '.error_msg',
                'span[id*="err" i]', 'div[id*="err" i]', 'div[id*="msg" i]', '.text-danger'
            ];
            var parts = [];
            for (var i = 0; i < selectors.length; i++) {
                var nodes = document.querySelectorAll(selectors[i]);
                for (var j = 0; j < nodes.length; j++) {
                    var el = nodes[j];
                    if (!__evIsVisible(el)) continue;
                    var txt = (el.innerText || el.textContent || '').replace(/\s+/g, ' ').trim();
                    if (txt.length >= 4 && txt.length <= 240 && parts.indexOf(txt) === -1) {
                        parts.push(txt);
                    }
                }
            }
            return parts.join(' | ');
        }
        function __evExtractKeyValues() {
            var kv = {};
            function putKv(k, v) {
                var ck = (k || '').replace(/[:\*\s]+/g, ' ').trim();
                var cv = (v || '').replace(/\s+/g, ' ').trim();
                if (!ck || !cv || ck.length < 2 || ck.length > 64 || cv.length > 220) return;
                if (ck.toLowerCase() === cv.toLowerCase()) return;
                if (!kv[ck]) kv[ck] = cv;
            }
            var trs = document.querySelectorAll('table tr');
            for (var r = 0; r < trs.length; r++) {
                if (!__evIsVisible(trs[r])) continue;
                var cells = trs[r].querySelectorAll('td, th');
                for (var c = 0; c + 1 < cells.length; c += 2) {
                    putKv(cells[c].innerText, cells[c + 1].innerText);
                }
            }
            var dts = document.querySelectorAll('dl dt');
            for (var d = 0; d < dts.length; d++) {
                if (!__evIsVisible(dts[d])) continue;
                var dd = dts[d].nextElementSibling;
                if (dd && dd.tagName === 'DD') putKv(dts[d].innerText, dd.innerText);
            }
            var rows = document.querySelectorAll('.row, .form-group, .ui-grid-row, .card-body > div');
            for (var ri = 0; ri < rows.length; ri++) {
                var row = rows[ri];
                if (!__evIsVisible(row)) continue;
                if (row.querySelector('input[type="text"], select')) continue;
                var children = [];
                for (var ci = 0; ci < row.children.length; ci++) {
                    if (__evIsVisible(row.children[ci])) children.push(row.children[ci]);
                }
                if (children.length === 2 || children.length === 4) {
                    for (var pair = 0; pair + 1 < children.length; pair += 2) {
                        putKv(children[pair].innerText, children[pair + 1].innerText);
                    }
                }
            }
            var labels = document.querySelectorAll('label, .font-weight-bold, strong, b');
            for (var li = 0; li < labels.length; li++) {
                var lb = labels[li];
                if (!__evIsVisible(lb)) continue;
                var next = lb.nextElementSibling;
                if (next && __evIsVisible(next) && !next.querySelector('input, select, button')) {
                    putKv(lb.innerText, next.innerText);
                }
            }
            return kv;
        }
        function __evExtractChallanRows() {
            function isCalendarOrHiddenTable(tbl, hdrs) {
                if (!tbl || !__evIsVisible(tbl)) return true;
                var cur = tbl;
                for (var depth = 0; depth < 6 && cur; depth++) {
                    var meta = ((cur.className || '') + ' ' + (cur.id || '')).toLowerCase();
                    if (/datepicker|calendar|datetime|ui-datepicker|flatpickr|pikaday|month|year-picker/.test(meta)) return true;
                    cur = cur.parentElement;
                }
                var weekdayHits = 0;
                for (var i = 0; i < hdrs.length; i++) {
                    if (/^(su|mo|tu|we|th|fr|sa|sun|mon|tue|wed|thu|fri|sat)$/.test(hdrs[i])) weekdayHits++;
                }
                return weekdayHits >= 4;
            }
            function looksLikeCalendarRow(cells) {
                var nonEmpty = 0, dayNums = 0;
                for (var i = 0; i < cells.length; i++) {
                    var v = (cells[i] || '').trim();
                    if (!v) continue;
                    nonEmpty++;
                    if (/^\d{1,2}$/.test(v) && parseInt(v, 10) >= 1 && parseInt(v, 10) <= 31) dayNums++;
                }
                return nonEmpty >= 4 && dayNums >= Math.ceil(nonEmpty * 0.7);
            }
            var rowsOut = [];
            var tables = document.querySelectorAll('table');
            for (var ti = 0; ti < tables.length; ti++) {
                var tbl = tables[ti];
                var headers = [];
                var ths = tbl.querySelectorAll('thead th, tr:first-child th');
                for (var hi = 0; hi < ths.length; hi++) {
                    headers.push((ths[hi].innerText || '').trim().toLowerCase());
                }
                if (isCalendarOrHiddenTable(tbl, headers)) continue;
                var headerBlob = headers.join(' ');
                var hasChallanHeader = /challan|violator|accused|amount|fine|offence|offense|status|rc|dl|cnr|case|court|receipt|payment|notice/.test(headerBlob);
                var trs = tbl.querySelectorAll('tbody tr');
                if (trs.length === 0) trs = tbl.querySelectorAll('tr');
                for (var ri = 0; ri < trs.length; ri++) {
                    var tds = trs[ri].querySelectorAll('td');
                    if (tds.length < 3) continue;
                    var cells = [];
                    for (var ci = 0; ci < tds.length; ci++) {
                        cells.push((tds[ci].innerText || '').replace(/\s+/g, ' ').trim());
                    }
                    if (looksLikeCalendarRow(cells)) continue;
                    var joined = cells.join(' ');
                    var joinedLower = joined.toLowerCase();
                    if (joinedLower.indexOf('no record') !== -1 || joinedLower.indexOf('not found') !== -1) continue;
                    var hasChallanToken = /[A-Z]{2}[A-Z0-9]{4,}\d{3,}/i.test(joined) || /\d{2,4}[-/]\d{2}[-/]\d{2,4}/.test(joined) || /pending|dispos|paid|court|challan/i.test(joined);
                    if (!hasChallanHeader && !hasChallanToken) continue;
                    rowsOut.push({ headers: headers, cells: cells });
                }
            }
            return rowsOut;
        }
        function __evGetInterceptedPayloads() {
            return Array.isArray(window.__evInterceptedPayloads) ? window.__evInterceptedPayloads.slice(-8) : [];
        }
    """.trimIndent()

    val INTERACTIVE_EXTRACT_JS: String = """
        (function() {
            $DOM_HELPER_JS
            var payload = {
                url: window.location.href || '',
                title: document.title || '',
                rows: __evExtractChallanRows(),
                fields: __evExtractKeyValues(),
                xhrPayloads: __evGetInterceptedPayloads(),
                bodyText: (document.body ? (document.body.innerText || '') : '').replace(/\s+/g, ' ').trim().slice(0, 6000)
            };
            return JSON.stringify(payload);
        })();
    """.trimIndent()
}
