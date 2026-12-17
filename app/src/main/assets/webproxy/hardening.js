(function () {
  'use strict';
  var name = __BRIDGE__;
  var injectedName = __INJECTED__;
  var encoding = __ENCODING__;
  var token = __TOKEN__;
  var receiver = __RECEIVER__;
  var policy = __POLICY__;
  var w = window;
  var isTop = false;
  try {
    isTop = w === w.top;
  } catch (e) {
  }
  var defineProperty = Object.defineProperty;
  var getOwnPropertyDescriptor = Object.getOwnPropertyDescriptor;
  var getPrototypeOf = Object.getPrototypeOf;
  var getOwnPropertyNames = Object.getOwnPropertyNames;
  var freeze = Object.freeze;
  var injected = w[injectedName];
  // The bridge exists only in the top document; the object of addJavascriptInterface stays
  try {
    delete w[injectedName];
  } catch (e) {
  }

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
  // Parsed before this script, so also before the policy that refuses inline styles
  if (document.documentElement) {
    document.documentElement.removeAttribute('style');
  }
  // A carrier is never seen, so nothing of its page is laid out: it measures neither fonts nor the
  // screen
  try {
    var hidden = new w.CSSStyleSheet();
    hidden.replaceSync(':root { display: none !important; }');
    document.adoptedStyleSheets = [hidden];
  } catch (e) {
  }

  // The policy that lets the page's strings into the DOM, but no javascript: URL, which would run
  // in a frame of about:blank, e.g. in a shadow root that no sweep sees
  var trustedTypes = w.trustedTypes;
  if (trustedTypes && trustedTypes.createPolicy) {
    var same = function (value) {
      return value;
    };
    try {
      trustedTypes.createPolicy('default', {
        createHTML: same,
        createScriptURL: same,
        createScript: function (value, type, sink) {
          return sink === 'Location href' ? null : value;
        }
      });
    } catch (e) {
    }
  }

  // Taken before the page runs, so that it can't change what the sweep below calls
  var uncurry = Function.prototype.bind.bind(Function.prototype.call);
  var applyOf = uncurry(Function.prototype.apply);
  var textIndex = uncurry(String.prototype.indexOf);
  function getterOf(owner, property) {
    var descriptor = owner && getOwnPropertyDescriptor(owner, property);
    return descriptor && descriptor.get ? uncurry(descriptor.get) : null;
  }

  function unavailable() {
    throw new w.TypeError('Unavailable in a carrier of a web proxy');
  }
  function remove(target, property, value) {
    for (var owner = target; owner; owner = getPrototypeOf(owner)) {
      if (owner !== target && !getOwnPropertyDescriptor(owner, property)) {
        continue;
      }
      // Without a value, as where it isn't supported: not in the object, or undefined where it
      // can't be deleted
      try {
        if (value === undefined && delete owner[property]) {
          continue;
        }
      } catch (e) {
      }
      try {
        defineProperty(owner, property, {
          get: function () {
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
  }
  function returnFalse() {
    return false;
  }
  function returnNull() {
    return null;
  }
  function returnZero() {
    return 0;
  }
  function doNothing() {
  }
  var resolved = w.Promise && w.Promise.resolve.bind(w.Promise);
  var Rect = w.DOMRect;
  var Point = w.DOMPoint;
  function zeroRect() {
    return Rect ? new Rect() :
      {x: 0, y: 0, width: 0, height: 0, top: 0, right: 0, bottom: 0, left: 0};
  }
  function zeroPoint() {
    return Point ? new Point() : {x: 0, y: 0};
  }
  function noRects() {
    var list = [];
    list.item = returnNull;
    return list;
  }
  function noMatch(query) {
    return {
      matches: false, media: '' + query, onchange: null, addListener: doNothing,
      removeListener: doNothing, addEventListener: doNothing, removeEventListener: doNothing,
      dispatchEvent: returnFalse
    };
  }
  // Inline styles of every element go to one of no document, so that the page can't show the
  // document or read media queries by if()
  var looseStyle = document.createElement('div').style;
  var addListener = w.addEventListener;
  var stopImmediately = uncurry(w.Event.prototype.stopImmediatePropagation);
  function stopEvent(event) {
    stopImmediately(event);
  }
  function lockList(owner, property) {
    if (owner && getOwnPropertyDescriptor(owner, property)) {
      try {
        defineProperty(owner, property, {
          get: function () {
            return [];
          },
          set: doNothing,
          configurable: false
        });
      } catch (e) {
      }
    }
  }
  var realmProperties = [
    'localStorage', 'sessionStorage', 'indexedDB', 'caches', 'openDatabase',
    'Worker', 'SharedWorker', 'ServiceWorker', 'BroadcastChannel', 'SharedArrayBuffer',
    'Audio', 'AudioContext', 'webkitAudioContext', 'OfflineAudioContext', 'MediaSource',
    'RTCPeerConnection', 'webkitRTCPeerConnection', 'RTCDataChannel', 'RTCSessionDescription',
    'RTCIceCandidate', 'WebAssembly', 'Notification', 'PaymentRequest', 'WebTransport',
    'OffscreenCanvas', 'WebGLRenderingContext', 'WebGL2RenderingContext',
    'webkitOfflineAudioContext', 'MediaRecorder', 'ManagedMediaSource', 'ImageCapture',
    'RTCRtpSender', 'RTCRtpReceiver', 'RTCRtpTransceiver', 'VideoEncoder', 'VideoDecoder',
    'AudioEncoder', 'AudioDecoder', 'ImageDecoder', 'speechSynthesis', 'SpeechSynthesisUtterance',
    'SpeechRecognition', 'webkitSpeechRecognition', 'FontFace', 'queryLocalFonts', 'styleMedia',
    'EyeDropper', 'PresentationRequest', 'ReportingObserver', 'KeyframeEffect',
    'showOpenFilePicker', 'showSaveFilePicker', 'showDirectoryPicker', 'getScreenDetails',
    'getComputedStyle', 'PerformanceObserver', 'PerformanceObserverEntryList', 'ResizeObserver',
    'ResizeObserverEntry', 'IntersectionObserver', 'IntersectionObserverEntry', 'ShadowRealm',
    'documentPictureInPicture', 'cookieStore', 'CookieStore', 'sharedStorage', 'SharedStorage',
    'webkitRequestFileSystem', 'webkitResolveLocalFileSystemURL', 'requestFileSystem',
    'XMLHttpRequest', 'XMLHttpRequestUpload'
  ];
  var navigatorProperties = [
    'serviceWorker', 'clipboard', 'geolocation', 'mediaDevices', 'usb', 'bluetooth', 'hid',
    'serial', 'nfc', 'credentials', 'share', 'wakeLock', 'storage', 'locks', 'xr', 'gpu',
    'mediaCapabilities', 'connection', 'permissions', 'presentation', 'keyboard', 'contacts',
    'devicePosture', 'webkitTemporaryStorage', 'webkitPersistentStorage', 'getBattery',
    'getGamepads', 'requestMediaKeySystemAccess', 'getInstalledRelatedApps', 'storageBuckets',
    'joinAdInterestGroup', 'leaveAdInterestGroup', 'runAdAuction',
    'clearOriginJoinedAdInterestGroups',
    'updateAdInterestGroups', 'createAuctionNonce', 'getInterestGroupAdAuctionData'
  ];
  var navigatorFunctions = [
    'sendBeacon', 'vibrate', 'getUserMedia', 'webkitGetUserMedia', 'registerProtocolHandler'
  ];
  var realmFunctions = ['open', 'print', 'alert', 'confirm', 'prompt', 'showModalDialog'];
  var frameTypes = ['HTMLIFrameElement', 'HTMLFrameElement', 'HTMLObjectElement'];
  // The same on every phone, as the user agent that the app gives carriers
  var navigatorValues = [
    ['platform', 'Linux armv81'], ['hardwareConcurrency', 8], ['deviceMemory', 8]
  ];
  var objectValues = [
    ['screen', 'width', 412], ['screen', 'height', 915], ['screen', 'availWidth', 412],
    ['screen', 'availHeight', 915], ['screen', 'colorDepth', 24], ['screen', 'pixelDepth', 24],
    ['document', 'fonts'], ['performance', 'memory']
  ];
  var prototypeValues = [
    ['HTMLCanvasElement', 'getContext', returnNull],
    ['HTMLCanvasElement', 'toDataURL', function () {
      return 'data:,';
    }],
    ['HTMLCanvasElement', 'toBlob', function () {
    }],
    ['HTMLCanvasElement', 'transferControlToOffscreen', returnNull],
    ['Document', 'getCSSCanvasContext', returnNull],
    ['HTMLMediaElement', 'canPlayType', function () {
      return '';
    }],
    ['CSSStyleSheet', 'insertRule', returnZero], ['CSSStyleSheet', 'addRule', function () {
      return -1;
    }],
    ['CSSStyleSheet', 'replace', function () {
      return resolved ? resolved(this) : undefined;
    }],
    ['CSSStyleSheet', 'replaceSync', doNothing], ['HTMLImageElement', 'currentSrc', ''],
    ['HTMLMediaElement', 'currentSrc', ''], ['ResizeObserverEntry', 'devicePixelContentBoxSize'],
    ['HTMLElement', 'style', looseStyle], ['SVGElement', 'style', looseStyle],
    ['MathMLElement', 'style', looseStyle], ['HTMLElement', 'attributeStyleMap'],
    ['SVGElement', 'attributeStyleMap'], ['MathMLElement', 'attributeStyleMap'],
    ['Element', 'animate'],
    ['Element', 'computedStyleMap'], ['Document', 'browsingTopics'],
    ['Document', 'hasStorageAccess'], ['Document', 'requestStorageAccess'],
    ['Document', 'hasPrivateToken'], ['Document', 'hasRedemptionRecord'],
    ['Performance', 'onresourcetimingbufferfull'],
    ['Performance', 'setResourceTimingBufferSize', doNothing],
    ['Element', 'getBoundingClientRect', zeroRect], ['Element', 'getClientRects', noRects],
    ['Range', 'getBoundingClientRect', zeroRect], ['Range', 'getClientRects', noRects],
    ['HTMLElement', 'offsetLeft', 0], ['HTMLElement', 'offsetTop', 0],
    ['HTMLElement', 'offsetWidth', 0], ['HTMLElement', 'offsetHeight', 0],
    ['HTMLElement', 'offsetParent', null], ['Element', 'clientLeft', 0],
    ['Element', 'clientTop', 0], ['Element', 'clientWidth', 0], ['Element', 'clientHeight', 0],
    ['Element', 'scrollLeft', 0], ['Element', 'scrollTop', 0], ['Element', 'scrollWidth', 0],
    ['Element', 'scrollHeight', 0],
    ['Document', 'elementFromPoint', returnNull], ['Document', 'elementsFromPoint', noRects],
    ['ShadowRoot', 'elementFromPoint', returnNull], ['ShadowRoot', 'elementsFromPoint', noRects],
    ['Document', 'caretPositionFromPoint', returnNull],
    ['Document', 'caretRangeFromPoint', returnNull], ['SVGGraphicsElement', 'getBBox', zeroRect],
    ['SVGTextContentElement', 'getComputedTextLength', returnZero],
    ['SVGTextContentElement', 'getSubStringLength', returnZero],
    ['SVGTextContentElement', 'getExtentOfChar', zeroRect],
    ['SVGTextContentElement', 'getStartPositionOfChar', zeroPoint],
    ['SVGTextContentElement', 'getEndPositionOfChar', zeroPoint],
    ['SVGGeometryElement', 'getTotalLength', returnZero],
    ['SVGGeometryElement', 'getPointAtLength', zeroPoint],
    ['SVGGeometryElement', 'isPointInFill', returnFalse],
    ['SVGGeometryElement', 'isPointInStroke', returnFalse],
    ['SVGLength', 'value', 0], ['SVGLength', 'convertToSpecifiedUnits', doNothing],
    ['SVGGraphicsElement', 'getCTM', returnNull],
    ['SVGGraphicsElement', 'getScreenCTM', returnNull],
    ['SVGTextContentElement', 'getCharNumAtPosition', function () {
      return -1;
    }]
  ];
  var data = w.navigator.userAgentData;
  if (data && data.brands && w.Promise) {
    var brands = [];
    var fullBrands = [];
    for (var b = 0; b < data.brands.length; b++) {
      var brand = data.brands[b];
      brands[b] = freeze({brand: brand.brand, version: brand.version});
      fullBrands[b] = freeze({brand: brand.brand, version: brand.version + '.0.0.0'});
    }
    freeze(brands);
    freeze(fullBrands);
    var major = (/Chrome\/(\d+)/.exec(w.navigator.userAgent) || [])[1];
    var mobile = !!data.mobile;
    var high = {
      architecture: '', bitness: '', formFactors: freeze([mobile ? 'Mobile' : 'Tablet']),
      fullVersionList: fullBrands,
      model: '', platformVersion: '10.0.0', uaFullVersion: major ? major + '.0.0.0' : '',
      wow64: false
    };
    var resolve = w.Promise.resolve.bind(w.Promise);
    var low = function () {
      return {brands: brands, mobile: mobile, platform: 'Android'};
    };
    navigatorValues[navigatorValues.length] = ['userAgentData', freeze({
      brands: brands,
      mobile: mobile,
      platform: 'Android',
      getHighEntropyValues: function (hints) {
        var values = low();
        for (var i = 0; hints && i < hints.length; i++) {
          var hint = '' + hints[i];
          if (getOwnPropertyDescriptor(high, hint)) {
            values[hint] = high[hint];
          }
        }
        return resolve(values);
      },
      toJSON: low
    })];
  }
  function harden(realm) {
    // No methods of arrays, which the page may have replaced by the time of a sweep
    var i;
    try {
      delete realm[injectedName];
    } catch (e) {
    }
    for (i = 0; i < prototypeValues.length; i++) {
      var owner = realm[prototypeValues[i][0]];
      if (owner && owner.prototype) {
        remove(owner.prototype, prototypeValues[i][1], prototypeValues[i][2]);
      }
    }
    for (i = 0; i < realmProperties.length; i++) {
      remove(realm, realmProperties[i]);
    }
    var globals = getOwnPropertyNames(realm);
    for (i = 0; i < globals.length; i++) {
      if (textIndex(globals[i], 'RTC') === 0 || textIndex(globals[i], 'webkitRTC') === 0) {
        remove(realm, globals[i]);
      }
    }
    var navigator = realm.navigator;
    for (i = 0; i < navigatorProperties.length; i++) {
      remove(navigator, navigatorProperties[i]);
    }
    for (i = 0; i < navigatorFunctions.length; i++) {
      remove(navigator, navigatorFunctions[i], returnFalse);
    }
    for (i = 0; i < realmFunctions.length; i++) {
      remove(realm, realmFunctions[i], returnNull);
    }
    remove(realm, 'matchMedia', noMatch);
    for (i = 0; i < navigatorValues.length; i++) {
      if (navigatorValues[i][0] in navigator) {
        remove(navigator, navigatorValues[i][0], navigatorValues[i][1]);
      }
    }
    remove(realm, 'devicePixelRatio', 2.625);
    for (i = 0; i < objectValues.length; i++) {
      var object = realm[objectValues[i][0]];
      if (object && objectValues[i][1] in object) {
        remove(object, objectValues[i][1], objectValues[i][2]);
      }
    }
    remove(realm.document, 'cookie', '');
    lockList(realm.Document && realm.Document.prototype, 'adoptedStyleSheets');
    lockList(realm.ShadowRoot && realm.ShadowRoot.prototype, 'adoptedStyleSheets');
    // A refusal of CSP names the source that srcset, picture or video chose; first, so before every
    // listener of the page, also of attributes
    try {
      applyOf(addListener, realm, ['securitypolicyviolation', stopEvent, true]);
    } catch (e) {
    }
    for (i = 0; i < frameTypes.length; i++) {
      var type = realm[frameTypes[i]];
      if (type) {
        remove(type.prototype, 'contentWindow', null);
        remove(type.prototype, 'contentDocument', null);
      }
    }
  }
  harden(w);

  // The script of the document start doesn't run in about:blank or where scripts are off, e.g.
  // sandbox="allow-same-origin", so frames leave the document
  try {
    var frames = 'iframe,frame,object,embed,fencedframe,portal';
    var nodePrototype = w.Node.prototype;
    var removeChild = uncurry(nodePrototype.removeChild);
    var parentNodeOf = getterOf(nodePrototype, 'parentNode') || function (node) {
      return node.parentNode;
    };
    var nodeTypeOf = getterOf(nodePrototype, 'nodeType') || function (node) {
      return node.nodeType;
    };
    var lengthOf = getterOf(w, 'length');
    var frameElementOf = getterOf(w, 'frameElement');
    var countOf = getterOf(w.NodeList.prototype, 'length') || function (list) {
      return list.length;
    };
    var targetOf = getterOf(w.Event.prototype, 'target') || function (event) {
      return event.target;
    };
    var contentOf = w.HTMLTemplateElement && getterOf(w.HTMLTemplateElement.prototype, 'content');
    var elementPrototype = w.Element.prototype;
    var queries = {
      1: uncurry(elementPrototype.querySelectorAll),
      9: uncurry(w.Document.prototype.querySelectorAll),
      11: w.DocumentFragment && uncurry(w.DocumentFragment.prototype.querySelectorAll)
    };
    var matchesSelector = elementPrototype.matches || elementPrototype.webkitMatchesSelector;
    var isFrame = matchesSelector ? uncurry(matchesSelector) : function () {
      return true;
    };
    var listen = uncurry(document.addEventListener);
    var Observer = w.MutationObserver;
    var observeWith = Observer && uncurry(Observer.prototype.observe);
    var roots = [];
    var add = function (list, value) {
      defineProperty(list, list.length, {value: value});
    };
    var removeFrame = function (element) {
      var parent = parentNodeOf(element);
      if (parent) {
        removeChild(parent, element);
      }
    };
    var lengthOfRealm = function (realm) {
      try {
        if (lengthOf) {
          return lengthOf(realm);
        }
      } catch (e) {
      }
      // Before Chrome 43 the page can replace window.length
      var count = 0;
      while (realm[count] !== undefined) {
        count++;
      }
      return count;
    };
    var frameElementOfRealm = function (realm) {
      try {
        return frameElementOf ? frameElementOf(realm) : realm.frameElement;
      } catch (e) {
        return realm.frameElement;
      }
    };
    var sweepRealm = function (realm, depth) {
      for (var i = lengthOfRealm(realm) - 1; i >= 0; i--) {
        var child = realm[i];
        var element = null;
        try {
          element = frameElementOfRealm(child);
        } catch (e) {
        }
        try {
          harden(child);
          if (depth < 8) {
            sweepRealm(child, depth + 1);
          }
        } catch (e) {
        }
        try {
          if (element) {
            removeFrame(element);
          }
        } catch (e) {
        }
      }
    };
    var sweepIn = function (container) {
      // Contents of templates too, each once
      var pending = [container];
      for (var next = 0; next < pending.length; next++) {
        var node = pending[next];
        var type = nodeTypeOf(node);
        var query = queries[type];
        if (!query) {
          continue;
        }
        var found = query(node, frames);
        for (var i = countOf(found) - 1; i >= 0; i--) {
          removeFrame(found[i]);
        }
        if (!contentOf) {
          continue;
        }
        var templates = query(node, 'template');
        for (var j = 0; j < countOf(templates); j++) {
          add(pending, contentOf(templates[j]));
        }
        if (type === 1) {
          try {
            add(pending, contentOf(node));
          } catch (e) {
          }
        }
      }
    };
    var sweep = function () {
      try {
        sweepIn(document);
        for (var i = 0; i < roots.length; i++) {
          sweepIn(roots[i]);
        }
      } catch (e) {
      }
      try {
        sweepRealm(w, 0);
      } catch (e) {
      }
    };
    var sweepAround = function (node) {
      // What isn't in the document yet, which an API that isn't wrapped may put there
      try {
        var root = node;
        for (var parent = parentNodeOf(root); parent; parent = parentNodeOf(root)) {
          root = parent;
        }
        if (root !== document) {
          sweepIn(root);
        }
      } catch (e) {
      }
    };
    var sweepInserted = function (event) {
      // Mutation events, which WebView fires until 127: only for frames, as one comes per node
      try {
        var node = targetOf(event);
        var hasFrames = nodeTypeOf(node) === 1 &&
          (isFrame(node, frames) || countOf(queries[1](node, frames)) > 0);
        if (hasFrames) {
          sweep();
        }
      } catch (e) {
      }
    };
    var watch = function (target) {
      // A frame of about:blank loads inside its insertion, and its load doesn't reach the window
      listen(target, 'load', sweep, true);
      listen(target, 'DOMNodeInserted', sweepInserted, true);
      if (Observer) {
        observeWith(new Observer(sweep), target, {childList: true, subtree: true});
      }
    };
    var lowerCase = uncurry(String.prototype.toLowerCase);
    var indexOf = uncurry(String.prototype.indexOf);
    var sliceOf = uncurry(String.prototype.slice);
    var written = '';
    var hasShadowRoot = function (text) {
      // Also a part of the name of the attribute, which a script in the text may write before the
      // rest of the text
      var name = sliceOf(text, -6) === 'shadow' || indexOf(text, 'shadowr') >= 0 ||
        indexOf(text, 'wroot') >= 0 || indexOf(text, 'rootmode') >= 0;
      return name || indexOf(text, 'shadowroot') >= 0;
    };
    var checkParsed = function (args) {
      var texts = [];
      for (var i = 0; i < args.length; i++) {
        add(texts, i === 0 ? '' + args[i] : args[i]);
      }
      if (texts.length && indexOf(lowerCase(texts[0]), 'shadowroot') >= 0) {
        unavailable();
      }
      return texts;
    };
    var startOf = w.Range && getterOf(w.Range.prototype, 'startContainer');
    var placeOf = function (target) {
      // Where a call puts nodes: also the parent of a node that replaces itself, or a range's tree
      try {
        return parentNodeOf(target) || target;
      } catch (e) {
        return startOf ? startOf(target) : null;
      }
    };
    var wrap = function (owner, method, check) {
      var original = owner && getOwnPropertyDescriptor(owner, method);
      if (!original || typeof original.value !== 'function') {
        return;
      }
      var call = original.value;
      defineProperty(owner, method, {
        value: function () {
          var result;
          var place = placeOf(this);
          var args = check ? check(arguments) : arguments;
          try {
            result = applyOf(call, this, args);
          } finally {
            sweep();
            sweepAround(place);
            sweepAround(this);
          }
          sweepAround(result);
          return result;
        },
        writable: false,
        configurable: false,
        enumerable: original.enumerable
      });
    };
    var wrapSetter = function (type, property) {
      var prototype = type && type.prototype;
      var original = prototype && getOwnPropertyDescriptor(prototype, property);
      if (!original || !original.set) {
        return;
      }
      var set = uncurry(original.set);
      defineProperty(prototype, property, {
        get: original.get,
        set: function (value) {
          var place = placeOf(this);
          try {
            set(this, value);
          } finally {
            sweep();
            sweepAround(place);
            sweepAround(this);
          }
        },
        configurable: false,
        enumerable: original.enumerable
      });
    };
    var methods = [
      [w.Node, ['appendChild', 'insertBefore', 'replaceChild']],
      [w.Element, ['append', 'prepend', 'after', 'before', 'replaceWith', 'replaceChildren',
        'insertAdjacentElement', 'insertAdjacentHTML', 'setHTML', 'moveBefore']],
      [w.CharacterData, ['after', 'before', 'replaceWith']],
      [w.DocumentType, ['after', 'before', 'replaceWith']],
      [w.Document, ['append', 'prepend', 'replaceChildren', 'execCommand', 'moveBefore',
        'importNode', 'adoptNode']],
      [w.DocumentFragment, ['append', 'prepend', 'replaceChildren', 'moveBefore']],
      [w.ShadowRoot, ['setHTML']],
      [w.Range, ['insertNode', 'surroundContents', 'createContextualFragment']],
      [w.HTMLSelectElement, ['add']],
      [w.HTMLOptionsCollection, ['add']],
      [w.XSLTProcessor, ['transformToFragment', 'transformToDocument']]
    ];
    for (var m = 0; m < methods.length; m++) {
      for (var n = 0; n < methods[m][1].length; n++) {
        wrap(methods[m][0] && methods[m][0].prototype, methods[m][1][n]);
      }
    }
    var wrapWrite = function (method) {
      var prototype = w.Document.prototype;
      var original = getOwnPropertyDescriptor(prototype, method);
      if (!original || typeof original.value !== 'function') {
        return;
      }
      var call = original.value;
      defineProperty(prototype, method, {
        value: function () {
          // Declarative shadow roots hide frames from every sweep, also when written in parts
          var texts = [];
          var text = '';
          for (var i = 0; i < arguments.length; i++) {
            add(texts, '' + arguments[i]);
            text += texts[i];
          }
          var isDocument = this === document;
          var stream = lowerCase((isDocument ? written : '') + text);
          if (hasShadowRoot(stream)) {
            unavailable();
          }
          try {
            applyOf(call, this, texts);
          } finally {
            sweep();
          }
          if (isDocument) {
            written = sliceOf(stream, -16);
          }
        },
        writable: false,
        configurable: false,
        enumerable: original.enumerable
      });
    };
    wrapWrite('write');
    wrapWrite('writeln');
    wrap(w.Element.prototype, 'setHTMLUnsafe', checkParsed);
    wrap(w.ShadowRoot && w.ShadowRoot.prototype, 'setHTMLUnsafe', checkParsed);
    wrap(w.Document, 'parseHTMLUnsafe', checkParsed);
    // Without the options that once gave it declarative shadow roots
    wrap(w.DOMParser && w.DOMParser.prototype, 'parseFromString', function (args) {
      return [args[0], args[1]];
    });
    var setters = [[w.Element, 'innerHTML'], [w.Element, 'outerHTML'],
      [w.ShadowRoot, 'innerHTML'], [w.Document, 'body'], [w.HTMLTableElement, 'caption'],
      [w.HTMLTableElement, 'tHead'], [w.HTMLTableElement, 'tFoot']];
    for (var s = 0; s < setters.length; s++) {
      wrapSetter(setters[s][0], setters[s][1]);
    }
    var attachShadow = elementPrototype.attachShadow;
    if (attachShadow) {
      defineProperty(elementPrototype, 'attachShadow', {
        value: function () {
          var root = applyOf(attachShadow, this, arguments);
          add(roots, root);
          watch(root);
          return root;
        },
        writable: false,
        configurable: false
      });
    }
    watch(document);
    // A media query or the density chooses what a preload by media, srcset, picture or a source of
    // video loads, even refused: neither the timing of loads nor the events of those elements tell
    var entryTypeOf = w.PerformanceEntry && getterOf(w.PerformanceEntry.prototype, 'entryType');
    var wrapEntries = function (method) {
      var prototype = w.Performance && w.Performance.prototype;
      var original = prototype && getOwnPropertyDescriptor(prototype, method);
      if (!original || typeof original.value !== 'function' || !entryTypeOf) {
        return;
      }
      var call = original.value;
      defineProperty(prototype, method, {
        value: function () {
          var all = applyOf(call, this, arguments);
          var kept = [];
          for (var i = 0; i < all.length; i++) {
            if (entryTypeOf(all[i]) !== 'resource') {
              add(kept, all[i]);
            }
          }
          return kept;
        },
        writable: false,
        configurable: false,
        enumerable: original.enumerable
      });
    };
    wrapEntries('getEntries');
    wrapEntries('getEntriesByType');
    wrapEntries('getEntriesByName');
    var tagNameOf = getterOf(elementPrototype, 'tagName');
    var stopLoads = function (event) {
      try {
        var name = tagNameOf ? tagNameOf(targetOf(event)) : '';
        if (name === 'LINK' || name === 'SOURCE') {
          stopImmediately(event);
        }
      } catch (e) {
      }
    };
    // A load doesn't reach the window, an error comes there first
    listen(document, 'load', stopLoads, true);
    try {
      listen(w, 'error', stopLoads, true);
    } catch (e) {
      w.addEventListener('error', stopLoads, true);
    }
  } catch (e) {
    // An engine without some of it still gets the bridge below
  }

  if (!isTop || !injected) {
    return;
  }

  // On old WebView the token, which frames can't read, signs the messages of this document
  var postRaw = injected.postMessage.bind(injected);
  var post = token ? function (value) {
    postRaw(token + value);
  } : postRaw;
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
    // WebView before Chrome 32 has neither ArrayBuffer.isView nor ArrayBuffer.prototype.slice
    var bytes = null;
    if (typeof value !== 'string') {
      if (value instanceof ArrayBuffer) {
        bytes = new Uint8Array(value);
      } else if (isView ? isView(value) : value instanceof Uint8Array) {
        bytes = new Uint8Array(value.buffer, value.byteOffset, value.byteLength);
      } else {
        throw new w.TypeError('Only strings, ArrayBuffers and typed arrays');
      }
    }
    if (encoding === 'binary') {
      var end = bytes ? bytes.byteOffset + bytes.byteLength : 0;
      post(bytes && !(value instanceof ArrayBuffer) ? value.buffer.slice(bytes.byteOffset, end) : value);
    } else if (bytes) {
      post('b' + toBase64(bytes));
    } else {
      post('t' + value);
    }
  }
  function receive(data) {
    if (encoding === 'base64' && typeof data === 'string') {
      data = data.charAt(0) === 'b' ? fromBase64(data.substring(1)) : data.substring(1);
    }
    if (typeof handler === 'function') {
      handler({data: data});
    }
  }
  if (receiver) {
    // Old WebView: the app calls it by evaluateJavascript in the top document
    defineProperty(w, receiver, {value: receive, writable: false, configurable: false});
  } else {
    injected.onmessage = function (event) {
      receive(event.data);
    };
  }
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
