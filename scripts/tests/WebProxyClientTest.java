/*
 * From the repository root, after :app:compileLegacyDebugKotlin (use ; as the path separator on Windows):
 * java -cp "<compiled Kotlin classes>:<platform android.jar>" scripts/tests/WebProxyClientTest.java
 */
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

// region @MadeByLLM("gpt-5", id = "webproxy-client-legacy")
public final class WebProxyClientTest {
  private static final Map<String, Integer> FIRST_API = Map.of(
    "android.webkit.WebResourceRequest", 21,
    "android.webkit.WebResourceError", 23,
    "android.webkit.RenderProcessGoneDetail", 26,
    "android.webkit.SafeBrowsingResponse", 27
  );

  private static void checkType (Class<?> type, int api, String member) {
    if (FIRST_API.getOrDefault(type.getTypeName(), 1) > api) {
      throw new AssertionError(member + " is not available on API " + api);
    }
  }

  private static Class<?> checkClient (int api, Class<?> parent, String... callbacks) throws ReflectiveOperationException {
    String suffix = api == 17 ? "" : "Api" + api;
    Class<?> client = Class.forName("tgx.webproxy.WebProxyCarrier$Client" + suffix, false, WebProxyClientTest.class.getClassLoader());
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
      if (missing.remove(method.getName())) {
        var parameters = method.getParameterTypes();
        android.webkit.WebViewClient.class.getMethod(method.getName(), parameters);
        // URL and error callbacks have legacy and request-based overloads.
        boolean request = parameters[1].getName().equals("android.webkit.WebResourceRequest");
        if (request != (api >= 21 && !method.getName().equals("onRenderProcessGone"))) {
          throw new AssertionError("Wrong overload: " + method);
        }
      }
    }
    if (!missing.isEmpty()) {
      throw new AssertionError("Missing " + missing + " on " + client);
    }
    return client;
  }

  public static void main (String[] args) throws ReflectiveOperationException {
    Class<?> legacy = checkClient(17, android.webkit.WebViewClient.class, "shouldOverrideUrlLoading",
      "shouldInterceptRequest", "onPageStarted", "onReceivedError", "onReceivedSslError");
    Class<?> api21 = checkClient(21, legacy, "shouldInterceptRequest");
    Class<?> api23 = checkClient(23, api21, "onReceivedError", "onReceivedHttpError");
    Class<?> api24 = checkClient(24, api23, "shouldOverrideUrlLoading");
    Class<?> api26 = checkClient(26, api24, "onRenderProcessGone");
    checkClient(27, api26, "onSafeBrowsingHit");
  }
}
// endregion
