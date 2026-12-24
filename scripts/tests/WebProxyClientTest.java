// region @MadeByLLM("gpt-6.3-astra", id = "webproxy-client-legacy")
/*
 * From the repository root after :app:compileLegacyDebugKotlin (use ; on Windows):
 * java -cp "<compiled Kotlin classes>:<platform android.jar>" scripts/tests/WebProxyClientTest.java
 */
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class WebProxyClientTest {
  private static final Map<String, Integer> FIRST_API = Map.ofEntries(
    Map.entry("android.net.NetworkCapabilities", 21),
    Map.entry("android.webkit.PermissionRequest", 21),
    Map.entry("android.webkit.WebChromeClient$FileChooserParams", 21),
    Map.entry("android.webkit.WebResourceRequest", 21),
    Map.entry("android.webkit.WebResourceError", 23),
    Map.entry("android.webkit.RenderProcessGoneDetail", 26),
    Map.entry("android.webkit.SafeBrowsingResponse", 27)
  );

  private static final Set<String> CALLBACK_NAMES =
    Arrays.stream(WebViewClient.class.getDeclaredMethods())
      .map(Method::getName)
      .collect(Collectors.toSet());

  private static void checkType (Class<?> type, int api, String member) {
    while (type.isArray()) {
      type = type.getComponentType();
    }
    if (FIRST_API.getOrDefault(type.getName(), 1) > api) {
      throw new AssertionError(member + " is not available on API " + api);
    }
  }

  private static Method callback (
    String name,
    Class<?>... parameters
  ) throws NoSuchMethodException {
    return WebViewClient.class.getMethod(name, parameters);
  }

  private static Class<?> checkClient (
    int api,
    Class<?> parent,
    Method... callbacks
  ) throws ReflectiveOperationException {
    String suffix = api == 17 ? "" : "Api" + api;
    Class<?> client = Class.forName(
      "tgx.webproxy.WebProxyCarrier$Client" + suffix,
      false,
      WebProxyClientTest.class.getClassLoader()
    );
    if (client.getSuperclass() != parent) {
      throw new AssertionError(client + " must inherit " + parent);
    }
    for (var constructor : client.getDeclaredConstructors()) {
      for (Class<?> parameter : constructor.getParameterTypes()) {
        checkType(parameter, api, constructor.toString());
      }
    }
    for (var field : client.getDeclaredFields()) {
      checkType(field.getType(), api, field.toString());
    }
    var missing = new HashSet<>(List.of(callbacks));
    for (Method method : client.getDeclaredMethods()) {
      checkType(method.getReturnType(), api, method.toString());
      for (Class<?> parameter : method.getParameterTypes()) {
        checkType(parameter, api, method.toString());
      }
      if (CALLBACK_NAMES.contains(method.getName())) {
        Method original = callback(method.getName(), method.getParameterTypes());
        int modifiers = method.getModifiers();
        if (!missing.remove(original) || original.getReturnType() != method.getReturnType() ||
            !Modifier.isPublic(modifiers) || Modifier.isStatic(modifiers) ||
            Modifier.isAbstract(modifiers)) {
          throw new AssertionError("Unexpected callback on API " + api + ": " + method);
        }
      }
    }
    if (!missing.isEmpty()) {
      throw new AssertionError("Missing " + missing + " on " + client);
    }
    return client;
  }

  public static void main (String[] args) throws ReflectiveOperationException {
    var view = WebView.class;
    var request = android.webkit.WebResourceRequest.class;
    var legacy = checkClient(
      17,
      WebViewClient.class,
      callback("shouldOverrideUrlLoading", view, String.class),
      callback("shouldInterceptRequest", view, String.class),
      callback("onPageStarted", view, String.class, android.graphics.Bitmap.class),
      callback("onReceivedError", view, int.class, String.class, String.class),
      callback(
        "onReceivedSslError",
        view,
        android.webkit.SslErrorHandler.class,
        android.net.http.SslError.class
      )
    );
    var api21 = checkClient(21, legacy, callback("shouldInterceptRequest", view, request));
    var api23 = checkClient(
      23,
      api21,
      callback("onReceivedError", view, request, android.webkit.WebResourceError.class),
      callback("onReceivedHttpError", view, request, android.webkit.WebResourceResponse.class)
    );
    // WebResourceRequest exists on API 21, but the URL overload and isRedirect() require API 24.
    var api24 = checkClient(24, api23, callback("shouldOverrideUrlLoading", view, request));
    var api26 = checkClient(
      26,
      api24,
      callback("onRenderProcessGone", view, android.webkit.RenderProcessGoneDetail.class)
    );
    checkClient(
      27,
      api26,
      callback(
        "onSafeBrowsingHit",
        view,
        request,
        int.class,
        android.webkit.SafeBrowsingResponse.class
      )
    );
  }
}
// endregion