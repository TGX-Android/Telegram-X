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
  var create = Object.create;
  var TypeErrorType = w.TypeError;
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

  // Taken before any script of the page, like everything that the script calls later
  var uncurry = Function.prototype.bind.bind(Function.prototype.call);
  var applyOf = uncurry(Function.prototype.apply);
  var textIndex = uncurry(String.prototype.indexOf);
  function getterOf(owner, property) {
    var descriptor = owner && getOwnPropertyDescriptor(owner, property);
    return descriptor && descriptor.get ? uncurry(descriptor.get) : null;
  }
  var iteratorKey = w.Symbol && w.Symbol.iterator;
  function freezeIntrinsics(realm) {
    // What the script's own objects, lists and functions inherit, and the iterator by which Web IDL
    // takes a list as a sequence, so that the page can't put a getter, an index or a method there
    var lists = realm.Array.prototype;
    var intrinsics = [realm.Object.prototype, lists, realm.Function.prototype];
    var values = iteratorKey && lists[iteratorKey];
    if (values) {
      var iterator = getPrototypeOf(applyOf(values, [], []));
      intrinsics[3] = iterator;
      intrinsics[4] = getPrototypeOf(iterator);
    }
    for (var i = 0; i < intrinsics.length; i++) {
      freeze(intrinsics[i]);
    }
  }
  function table(names) {
    var result = create(null);
    for (var i = 0; i < names.length; i++) {
      result[names[i]] = true;
    }
    return result;
  }

  function unavailable() {
    throw new TypeErrorType('Unavailable in a carrier of a web proxy');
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
    defineProperty(list, 'item',
      {value: returnNull, writable: true, enumerable: true, configurable: true});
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
    'EyeDropper', 'PresentationRequest', 'ReportingObserver', 'KeyframeEffect', 'customElements',
    'CustomElementRegistry',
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
  var frameTypes = ['HTMLIFrameElement', 'HTMLFrameElement', 'HTMLObjectElement',
    'HTMLEmbedElement'];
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
    ['Element', 'animate'], ['Element', 'createShadowRoot'], ['Element', 'webkitCreateShadowRoot'],
    ['Element', 'computedStyleMap'], ['Document', 'browsingTopics'],
    ['Document', 'hasStorageAccess'], ['Document', 'requestStorageAccess'],
    ['Document', 'hasPrivateToken'], ['Document', 'hasRedemptionRecord'],
    ['Performance', 'onresourcetimingbufferfull'],
    ['Performance', 'setResourceTimingBufferSize', doNothing],
    ['HTMLLinkElement', 'import'], ['Document', 'customElementRegistry'],
    ['Element', 'customElementRegistry'], ['ShadowRoot', 'customElementRegistry'],
    // A written script runs inside the write, and open() erases the listeners below
    ['HTMLDocument', 'write', doNothing], ['HTMLDocument', 'writeln', doNothing],
    ['HTMLDocument', 'open', function () {
      return this;
    }],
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
        var names = [];
        for (var i = 0; hints && i < hints.length; i++) {
          names[i] = '' + hints[i];
        }
        var values = low();
        for (var j = 0; j < names.length; j++) {
          if (getOwnPropertyDescriptor(high, names[j])) {
            values[names[j]] = high[names[j]];
          }
        }
        return resolve(values);
      },
      toJSON: low
    })];
  }
  function harden(realm) {
    var i;
    try {
      freezeIntrinsics(realm);
    } catch (e) {
    }
    try {
      delete realm[injectedName];
    } catch (e) {
    }
    // A carrier is never seen, so nothing of its page is laid out: it measures neither fonts nor
    // the screen
    try {
      var hidden = new realm.CSSStyleSheet();
      hidden.replaceSync(':root { display: none !important; }');
      realm.document.adoptedStyleSheets = [hidden];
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
        remove(type.prototype, 'getSVGDocument', returnNull);
      }
    }
    // Nor from a frame to its element, whose tree the frame's code would reach, e.g. a closed
    // shadow root
    remove(realm, 'frameElement');
  }
  // Before harden() takes it from every realm: the sweep's way from a realm to its frame
  var frameElementOf = getterOf(w, 'frameElement');
  harden(w);

  // The script of the document start doesn't run in about:blank or where scripts are off, e.g.
  // sandbox="allow-same-origin", so frames leave the document
  try {
    var frames = 'iframe,frame,object,embed,fencedframe,portal';
    var nodePrototype = w.Node.prototype;
    var removeChild = uncurry(nodePrototype.removeChild);
    var compareNodes = uncurry(nodePrototype.compareDocumentPosition);
    var createRange = uncurry(w.Document.prototype.createRange);
    var selectNode = uncurry(w.Range.prototype.selectNode);
    var startOf = getterOf(w.Range.prototype, 'startContainer');
    var parentNodeOf = getterOf(nodePrototype, 'parentNode') || function (node) {
      // Before Chrome 43 a property of each node, which the page may redefine: by a range instead
      var range = createRange(document);
      try {
        selectNode(range, node);
      } catch (e) {
        return null;
      }
      return startOf ? startOf(range) : range.startContainer;
    };
    var lengthOf = getterOf(w, 'length');
    var countOf = getterOf(w.NodeList.prototype, 'length') || function (list) {
      return list.length;
    };
    var targetOf = getterOf(w.Event.prototype, 'target') || function (event) {
      return event.target;
    };
    var contentOf = w.HTMLTemplateElement &&
      getterOf(w.HTMLTemplateElement.prototype, 'content');
    var elementPrototype = w.Element.prototype;
    var shadowOf = getterOf(elementPrototype, 'shadowRoot');
    var queries = create(null);
    queries[1] = uncurry(elementPrototype.querySelectorAll);
    queries[9] = uncurry(w.Document.prototype.querySelectorAll);
    queries[11] = w.DocumentFragment && uncurry(w.DocumentFragment.prototype.querySelectorAll);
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
    var removeElement = elementPrototype.remove && uncurry(elementPrototype.remove);
    var removeFrame = function (element) {
      if (removeElement) {
        removeElement(element);
        return;
      }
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
      // Before Chrome 43 the page can replace window.length; the frames are its own indices
      var count = 0;
      while (getOwnPropertyDescriptor(realm, count)) {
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
    var hardenRealms = function (realm, depth) {
      for (var i = lengthOfRealm(realm) - 1; i >= 0; i--) {
        try {
          var child = realm[i];
          harden(child);
          if (depth < 8) {
            hardenRealms(child, depth + 1);
          }
        } catch (e) {
        }
      }
    };
    var elementsOfRealms = function (realm) {
      // Also of frames that no query finds; before harden() takes frameElement, which old engines
      // give only by the property
      var elements = [];
      for (var i = lengthOfRealm(realm) - 1; i >= 0; i--) {
        try {
          var element = frameElementOfRealm(realm[i]);
          if (element) {
            add(elements, element);
          }
        } catch (e) {
        }
      }
      return elements;
    };
    var addContent = function (pending, types, template) {
      try {
        if (contentOf) {
          add(pending, contentOf(template));
          add(types, 11);
        } else if (w.HTMLTemplateElement) {
          // Before Chrome 43 the content is a property of each template, which the page may replace
          removeFrame(template);
        }
      } catch (e) {
        // A template of SVG has no content
      }
    };
    var nodeKinds = [1, 11, 9];
    var sweepNode = function (pending, types, next) {
      var node = pending[next];
      var type = types[next];
      var found = null;
      if (type) {
        found = queries[type](node, frames);
      }
      // Else by the queries, which check their receivers, not by a type the page could redefine
      for (var t = 0; !found && t < nodeKinds.length; t++) {
        try {
          found = queries[nodeKinds[t]](node, frames);
          type = nodeKinds[t];
        } catch (e) {
        }
      }
      if (!found) {
        return;
      }
      var query = queries[type];
      for (var i = countOf(found) - 1; i >= 0; i--) {
        try {
          removeFrame(found[i]);
        } catch (e) {
        }
      }
      if (shadowOf) {
        var hosts = query(node, '*');
        for (var k = 0; k < countOf(hosts); k++) {
          var root = shadowOf(hosts[k]);
          if (root) {
            add(pending, root);
            add(types, 11);
          }
        }
      }
      var templates = query(node, 'template');
      for (var j = 0; j < countOf(templates); j++) {
        addContent(pending, types, templates[j]);
      }
      if (type === 1 && isFrame(node, 'template')) {
        addContent(pending, types, node);
      }
    };
    var sweepIn = function (container, type) {
      // Every tree whose nodes the page can reach, e.g. by the indexed setter of a select: open
      // shadow roots and contents of templates too, each once
      var pending = [container];
      var types = [type];
      for (var next = 0; next < pending.length; next++) {
        try {
          sweepNode(pending, types, next);
        } catch (e) {
        }
      }
    };
    var sweep = function () {
      var elements = [];
      try {
        elements = elementsOfRealms(w);
      } catch (e) {
      }
      // Every realm hardened before any frame leaves, as a removal may run page code
      try {
        hardenRealms(w, 0);
      } catch (e) {
      }
      sweepIn(document, 9);
      for (var i = 0; i < roots.length; i++) {
        sweepIn(roots[i], 11);
      }
      for (var j = 0; j < elements.length; j++) {
        try {
          removeFrame(elements[j]);
        } catch (e) {
        }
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
        var hasFrames = isFrameNode(node) || countOf(queries[1](node, frames)) > 0;
        if (hasFrames) {
          sweep();
        }
      } catch (e) {
      }
    };
    var observed = create(null);
    observed.childList = true;
    observed.subtree = true;
    freeze(observed);
    var watch = function (target) {
      // A frame of about:blank loads inside its insertion, and its load doesn't reach the window
      listen(target, 'load', sweep, true);
      listen(target, 'DOMNodeInserted', sweepInserted, true);
      if (Observer) {
        observeWith(new Observer(sweep), target, observed);
      }
    };
    var lowerCase = uncurry(String.prototype.toLowerCase);
    var indexOf = uncurry(String.prototype.indexOf);
    var createText = uncurry(w.Document.prototype.createTextNode);
    var frameTags = ['<iframe', '<frame', '<object', '<embed', '<fencedframe', '<portal'];
    var isNode = function (value) {
      try {
        return compareNodes(value, value) === 0;
      } catch (e) {
        return false;
      }
    };
    var isFrameNode = function (node) {
      try {
        return isNode(node) && isFrame(node, frames);
      } catch (e) {
        return false;
      }
    };
    var withoutFrames = function (args) {
      // Else page code that runs inside the call, e.g. a script inserted with a frame, would reach
      // its realm before the sweep after it
      var safe = [];
      for (var i = 0; i < args.length; i++) {
        var value = args[i];
        if (isFrameNode(value)) {
          value = createText(document, '');
        } else if (isNode(value)) {
          try {
            sweepIn(value);
          } catch (e) {
          }
        }
        add(safe, value);
      }
      return safe;
    };
    var textOf = function (value) {
      // Parsing into the document runs no sweep before its end
      var text = '' + value;
      var lower = lowerCase(text);
      for (var i = 0; i < frameTags.length; i++) {
        if (indexOf(lower, frameTags[i]) >= 0) {
          unavailable();
        }
      }
      return text;
    };
    var checkText = function (index) {
      return function (args) {
        var texts = [];
        for (var i = 0; i < args.length; i++) {
          add(texts, i === index ? textOf(args[i]) : args[i]);
        }
        return texts;
      };
    };
    var checkParsed = function (args) {
      var texts = checkText(0)(args);
      if (texts.length && indexOf(lowerCase(texts[0]), 'shadowroot') >= 0) {
        unavailable();
      }
      return texts;
    };
    var checkCommand = function (args) {
      var texts = [];
      for (var i = 0; i < args.length; i++) {
        add(texts, i === 0 ? '' + args[i] : args[i]);
      }
      return lowerCase(texts[0] || '') === 'inserthtml' ? checkText(2)(texts) : texts;
    };
    var placeOf = function (target) {
      // Where a call puts nodes: also the parent of a node that replaces itself, or a range's tree
      try {
        return parentNodeOf(target) || target;
      } catch (e) {
      }
      try {
        return startOf ? startOf(target) : null;
      } catch (e) {
        return null;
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
          var checked = check ? check(arguments) : arguments;
          var place = placeOf(this);
          var args = withoutFrames(checked);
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
    var wrapSetter = function (type, property, check) {
      var prototype = type && type.prototype;
      var original = prototype && getOwnPropertyDescriptor(prototype, property);
      if (!original || !original.set) {
        return;
      }
      var set = uncurry(original.set);
      defineProperty(prototype, property, {
        get: original.get,
        set: function (value) {
          var safe = check(value);
          var place = placeOf(this);
          try {
            set(this, safe);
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
        'insertAdjacentElement', 'moveBefore']],
      [w.CharacterData, ['after', 'before', 'replaceWith']],
      [w.DocumentType, ['after', 'before', 'replaceWith']],
      [w.Document, ['append', 'prepend', 'replaceChildren', 'moveBefore', 'importNode',
        'adoptNode']],
      [w.DocumentFragment, ['append', 'prepend', 'replaceChildren', 'moveBefore']],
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
    wrap(w.Element.prototype, 'insertAdjacentHTML', checkText(1));
    wrap(w.Document.prototype, 'execCommand', checkCommand);
    wrap(w.Element.prototype, 'setHTML', checkParsed);
    wrap(w.ShadowRoot && w.ShadowRoot.prototype, 'setHTML', checkParsed);
    wrap(w.Element.prototype, 'setHTMLUnsafe', checkParsed);
    wrap(w.ShadowRoot && w.ShadowRoot.prototype, 'setHTMLUnsafe', checkParsed);
    wrap(w.Document, 'parseHTMLUnsafe', checkParsed);
    // Without the options that once gave it declarative shadow roots
    wrap(w.DOMParser && w.DOMParser.prototype, 'parseFromString', function (args) {
      return [args[0], args[1]];
    });
    var markupOf = function (value) {
      return textOf(value === null ? '' : value);
    };
    var nodeOf = function (value) {
      return withoutFrames([value])[0];
    };
    var setters = [[w.Element, 'innerHTML', markupOf], [w.Element, 'outerHTML', markupOf],
      [w.ShadowRoot, 'innerHTML', markupOf], [w.Document, 'body', nodeOf],
      [w.HTMLTableElement, 'caption', nodeOf], [w.HTMLTableElement, 'tHead', nodeOf],
      [w.HTMLTableElement, 'tFoot', nodeOf]];
    for (var s = 0; s < setters.length; s++) {
      wrapSetter(setters[s][0], setters[s][1], setters[s][2]);
    }
    var wrapGetter = function (type, property) {
      // Trees that the page gets without a call above, whose nodes the indexed setter of a select
      // may put into the document
      var prototype = type && type.prototype;
      var original = prototype && getOwnPropertyDescriptor(prototype, property);
      if (!original || !original.get) {
        return;
      }
      var get = uncurry(original.get);
      defineProperty(prototype, property, {
        get: function () {
          var value = get(this);
          if (value !== null && typeof value === 'object' && isNode(value)) {
            try {
              sweepIn(value);
            } catch (e) {
            }
          }
          return value;
        },
        set: original.set,
        configurable: false,
        enumerable: original.enumerable
      });
    };
    wrapGetter(w.HTMLTemplateElement, 'content');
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
    // Events that the page doesn't get, as where they're gone: mutation events, which WebView
    // fires until 127 and which run page code inside an insertion or a removal, also ours of a
    // frame, and a full buffer of timing, whose count of loads would tell what media chose
    var droppedEvents = table(['DOMNodeInserted', 'DOMNodeRemoved', 'DOMSubtreeModified',
      'DOMNodeInsertedIntoDocument', 'DOMNodeRemovedFromDocument', 'DOMCharacterDataModified',
      'DOMAttrModified', 'resourcetimingbufferfull']);
    // Every listener and handler of the page on a node, a document or the window sweeps before it
    // runs, whatever fires its event synchronously: the parser, a call or a removal
    var originals = [];
    var wrappers = [];
    var foundWrapper = function (listener) {
      for (var i = 0; i < originals.length; i++) {
        if (originals[i] === listener) {
          return wrappers[i];
        }
      }
      return null;
    };
    var wrapperOf = function (listener) {
      var isObject = listener !== null && typeof listener === 'object';
      if (typeof listener !== 'function' && !isObject) {
        return listener;
      }
      var wrapper = foundWrapper(listener);
      if (wrapper) {
        return wrapper;
      }
      wrapper = isObject ? function (event) {
        sweep();
        var handle = listener.handleEvent;
        return typeof handle === 'function' ? applyOf(handle, listener, [event]) : undefined;
      } : function () {
        sweep();
        return applyOf(listener, this, arguments);
      };
      add(originals, listener);
      add(wrappers, wrapper);
      return wrapper;
    };
    var originalOf = function (wrapper) {
      for (var i = 0; i < wrappers.length; i++) {
        if (wrappers[i] === wrapper) {
          return originals[i];
        }
      }
      return wrapper;
    };
    var isPageTarget = function (target) {
      return target === w || isNode(target);
    };
    var wrapListen = function (owner, method) {
      var original = owner && getOwnPropertyDescriptor(owner, method);
      if (!original || typeof original.value !== 'function') {
        return;
      }
      var call = original.value;
      var adds = method === 'addEventListener';
      defineProperty(owner, method, {
        value: function (type) {
          var args = ['' + type];
          if (adds && droppedEvents[args[0]] === true) {
            return;
          }
          var isPage = isPageTarget(this);
          for (var i = 1; i < arguments.length; i++) {
            var value = arguments[i];
            if (i === 1 && isPage) {
              value = adds ? wrapperOf(value) : foundWrapper(value) || value;
            }
            add(args, value);
          }
          return applyOf(call, this, args);
        },
        writable: false,
        configurable: false,
        enumerable: original.enumerable
      });
    };
    var listenOwners = w.EventTarget ? [w.EventTarget.prototype] :
      [nodePrototype, w, getPrototypeOf(w)];
    for (var o = 0; o < listenOwners.length; o++) {
      wrapListen(listenOwners[o], 'addEventListener');
      wrapListen(listenOwners[o], 'removeEventListener');
    }
    var wrapHandlers = function (owner) {
      var names = owner ? getOwnPropertyNames(owner) : [];
      for (var i = 0; i < names.length; i++) {
        var original = indexOf(names[i], 'on') === 0 && getOwnPropertyDescriptor(owner, names[i]);
        if (original && original.get && original.set && original.configurable) {
          wrapHandler(owner, names[i], original);
        }
      }
    };
    var wrapHandler = function (owner, name, original) {
      var get = uncurry(original.get);
      var set = uncurry(original.set);
      defineProperty(owner, name, {
        get: function () {
          return originalOf(get(this));
        },
        set: function (value) {
          set(this, wrapperOf(value));
        },
        configurable: false,
        enumerable: original.enumerable
      });
    };
    var kinds = getOwnPropertyNames(w);
    wrapHandlers(w);
    for (var h = 0; h < kinds.length; h++) {
      var kind = kinds[h];
      var isKind = kind === 'Window' || kind === 'Document' || kind === 'ShadowRoot' ||
        indexOf(kind, 'Element') >= 0 && indexOf(kind, 'Element') === kind.length - 7;
      var type = isKind && getOwnPropertyDescriptor(w, kind);
      if (type && typeof type.value === 'function' && type.value.prototype) {
        wrapHandlers(type.value.prototype);
      }
    }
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
  var Buffer = w.ArrayBuffer;
  var Bytes = w.Uint8Array;
  var isView = Buffer.isView;
  var views = getPrototypeOf(Bytes.prototype);
  var bufferLengthOf = getterOf(Buffer.prototype, 'byteLength');
  // Before %TypedArray% each type has getters of its own, which check their receivers
  var viewOwners = [views, w.DataView && w.DataView.prototype];
  var viewTypes = ['Uint8Array', 'Int8Array', 'Uint8ClampedArray', 'Int16Array', 'Uint16Array',
    'Int32Array', 'Uint32Array', 'Float32Array', 'Float64Array'];
  for (var v = 0; v < viewTypes.length; v++) {
    viewOwners[viewOwners.length] = w[viewTypes[v]] && w[viewTypes[v]].prototype;
  }
  var viewSlots = [];
  for (var u = 0; u < viewOwners.length; u++) {
    var slotsOfView = [getterOf(viewOwners[u], 'buffer'), getterOf(viewOwners[u], 'byteOffset'),
      getterOf(viewOwners[u], 'byteLength')];
    if (slotsOfView[0] && slotsOfView[1] && slotsOfView[2]) {
      viewSlots[viewSlots.length] = slotsOfView;
    }
  }
  var bufferOf = getterOf(views, 'buffer') || getterOf(Bytes.prototype, 'buffer');
  var lengthOfView = getterOf(views, 'byteLength') || getterOf(Bytes.prototype, 'byteLength');
  var setBytes = uncurry(Bytes.prototype.set);
  var fromCharCode = w.String.fromCharCode;
  var charAt = uncurry(w.String.prototype.charAt);
  var substringOf = uncurry(w.String.prototype.substring);
  var charCodeAt = uncurry(w.String.prototype.charCodeAt);
  var join = uncurry(w.Array.prototype.join);
  var dataOf = w.MessageEvent && getterOf(w.MessageEvent.prototype, 'data');
  var btoa = w.btoa;
  var atob = w.atob;
  function slot(getter, value, property) {
    return getter ? getter(value) : value[property];
  }
  function bytesOf(value) {
    if (bufferLengthOf) {
      try {
        return new Bytes(value, 0, bufferLengthOf(value));
      } catch (e) {
      }
    } else if (value instanceof Buffer) {
      return new Bytes(value);
    }
    // WebView before Chrome 32 has no ArrayBuffer.isView
    if (!(isView ? isView(value) : value instanceof Bytes)) {
      throw new TypeErrorType('Only strings, ArrayBuffers and typed arrays');
    }
    for (var i = 0; i < viewSlots.length; i++) {
      try {
        return new Bytes(viewSlots[i][0](value), viewSlots[i][1](value), viewSlots[i][2](value));
      } catch (e) {
      }
    }
    return new Bytes(value.buffer, value.byteOffset, value.byteLength);
  }
  function toBase64(bytes) {
    var length = slot(lengthOfView, bytes, 'byteLength');
    var chunks = [];
    for (var i = 0; i < length; i += 0x8000) {
      var codes = [];
      for (var j = i; j < length && j < i + 0x8000; j++) {
        codes[j - i] = bytes[j];
      }
      chunks[chunks.length] = applyOf(fromCharCode, null, codes);
    }
    return btoa(join(chunks, ''));
  }
  function fromBase64(text) {
    var binary = atob(text);
    var buffer = new Buffer(binary.length);
    var bytes = new Bytes(buffer);
    for (var i = 0; i < binary.length; i++) {
      bytes[i] = charCodeAt(binary, i);
    }
    return buffer;
  }
  function postMessage(value) {
    if (typeof value === 'string') {
      post(encoding === 'binary' ? value : 't' + value);
      return;
    }
    var bytes = bytesOf(value);
    if (encoding !== 'binary') {
      post('b' + toBase64(bytes));
      return;
    }
    // A copy of what the view shows, as the bytes around it stay the page's
    var copy = new Bytes(slot(lengthOfView, bytes, 'byteLength'));
    setBytes(copy, bytes);
    post(slot(bufferOf, copy, 'buffer'));
  }
  function receive(data) {
    if (encoding === 'base64' && typeof data === 'string') {
      data = charAt(data, 0) === 'b' ? fromBase64(substringOf(data, 1)) : substringOf(data, 1);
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
      // WebView gives a plain object with its own data, or a MessageEvent
      var own = getOwnPropertyDescriptor(event, 'data');
      receive(own ? own.value : dataOf && dataOf(event));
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
