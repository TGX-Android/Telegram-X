// Runs before the scripts of the page in every document of the carrier of a web proxy, also in
// frames of about:blank and srcdoc, which take its origin. "__ORIGIN__", "__BRIDGE__" and
// "__ENCODING__" are put in by WebProxyCarrier: the origin of the relay, the name of the bridge
// object, and "binary" when messages may be ArrayBuffers or "base64" when they cross as strings.
// The CSP is the boundary; the shims take away what the CSP doesn't cover or what a bug of the
// engine could leave open, and can't be replaced by the page.
(function () {
  'use strict';
  var origin = '__ORIGIN__';
  var name = '__BRIDGE__';
  var encoding = '__ENCODING__';
  var w = window;
  var isTop = false;
  try {
    isTop = w === w.top;
  } catch (e) {
  }
  var defineProperty = Object.defineProperty;
  var freeze = Object.freeze;
  var injected = w[name];
  // The bridge exists only in the top document: the listener injects it into every frame of the
  // origin as a plain writable property
  try {
    delete w[name];
  } catch (e) {
  }

  // A CSP from the start of the document, independent of the headers of the response
  var host = origin.replace(/^https:\/\//, '');
  var policy = "default-src 'none'; base-uri 'none'; child-src 'none'; " +
    'connect-src https://' + host + ' wss://' + host + "; font-src 'none'; " +
    "form-action 'none'; frame-src 'none'; img-src 'none'; manifest-src 'none'; " +
    "media-src 'none'; object-src 'none'; script-src 'unsafe-inline'; style-src 'none'; " +
    "worker-src 'none'";
  var document = w.document;
  function meta(httpEquiv, content) {
    var element = document.createElement('meta');
    element.httpEquiv = httpEquiv;
    element.content = content;
    var head = document.head;
    if (!head) {
      head = document.createElement('head');
      (document.documentElement || document.appendChild(document.createElement('html')))
        .appendChild(head);
    }
    head.insertBefore(element, head.firstChild);
  }
  meta('Content-Security-Policy', policy);
  meta('x-dns-prefetch-control', 'off');

  // Shims that the page can't replace: storage, workers, channels, audio, devices, windows
  function unavailable() {
    throw new w.TypeError('Unavailable in a carrier of a web proxy');
  }
  function remove(target, property, value) {
    try {
      defineProperty(target, property, {
        get: value === undefined ? unavailable : function () {
          return value;
        },
        set: function () {
        },
        configurable: false,
        enumerable: false
      });
    } catch (e) {
    }
  }
  [
    'localStorage', 'sessionStorage', 'indexedDB', 'caches', 'openDatabase',
    'Worker', 'SharedWorker', 'ServiceWorker', 'BroadcastChannel', 'SharedArrayBuffer',
    'Audio', 'AudioContext', 'webkitAudioContext', 'OfflineAudioContext', 'MediaSource',
    'RTCPeerConnection', 'webkitRTCPeerConnection', 'RTCDataChannel', 'RTCSessionDescription',
    'RTCIceCandidate', 'WebAssembly', 'Notification', 'PaymentRequest'
  ].forEach(function (property) {
    remove(w, property);
  });
  [
    'serviceWorker', 'clipboard', 'geolocation', 'mediaDevices', 'usb', 'bluetooth', 'hid',
    'serial', 'nfc', 'credentials', 'share', 'wakeLock', 'storage', 'locks', 'xr'
  ].forEach(function (property) {
    remove(w.navigator, property);
  });
  ['sendBeacon', 'vibrate', 'getUserMedia', 'webkitGetUserMedia', 'registerProtocolHandler']
    .forEach(function (property) {
      remove(w.navigator, property, function () {
        return false;
      });
    });
  ['open', 'print', 'alert', 'confirm', 'prompt', 'showModalDialog'].forEach(function (property) {
    remove(w, property, function () {
      return null;
    });
  });
  remove(document, 'cookie', '');

  if (!isTop || !injected) {
    return;
  }

  // The bridge of the top document: frozen, with postMessage of strings and binary data only
  var post = injected.postMessage.bind(injected);
  var handler = null;
  var ArrayBuffer = w.ArrayBuffer;
  var isView = ArrayBuffer.isView;
  var Uint8Array = w.Uint8Array;
  var fromCharCode = w.String.fromCharCode;
  var btoa = w.btoa;
  var atob = w.atob;
  function toBase64(bytes) {
    var chunks = [];
    for (var i = 0; i < bytes.length; i += 0x8000) {
      chunks.push(fromCharCode.apply(null, bytes.subarray(i, i + 0x8000)));
    }
    return btoa(chunks.join(''));
  }
  function fromBase64(text) {
    var binary = atob(text);
    var bytes = new Uint8Array(binary.length);
    for (var i = 0; i < binary.length; i++) {
      bytes[i] = binary.charCodeAt(i);
    }
    return bytes.buffer;
  }
  function postMessage(value) {
    var buffer = null;
    if (value instanceof ArrayBuffer) {
      buffer = value;
    } else if (isView(value)) {
      buffer = value.buffer.slice(value.byteOffset, value.byteOffset + value.byteLength);
    } else if (typeof value !== 'string') {
      throw new w.TypeError('Only strings, ArrayBuffers and typed arrays');
    }
    if (encoding === 'binary') {
      post(buffer || value);
    } else if (buffer) {
      post('b' + toBase64(new Uint8Array(buffer)));
    } else {
      post('t' + value);
    }
  }
  injected.onmessage = function (event) {
    var data = event.data;
    if (encoding === 'base64' && typeof data === 'string') {
      data = data.charAt(0) === 'b' ? fromBase64(data.substring(1)) : data.substring(1);
    }
    if (typeof handler === 'function') {
      handler({data: data});
    }
  };
  var bridge = {};
  defineProperty(bridge, 'postMessage', {value: postMessage, enumerable: true});
  defineProperty(bridge, 'onmessage', {
    get: function () {
      return handler;
    },
    set: function (value) {
      handler = value;
    },
    enumerable: true
  });
  freeze(bridge);
  defineProperty(w, name, {value: bridge, writable: false, configurable: false, enumerable: false});
})();
