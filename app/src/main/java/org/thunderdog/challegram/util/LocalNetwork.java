/*
 * This file is a part of Telegram X
 * Copyright © 2014 (tgx-android@pm.me)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * File created on 05/12/2026
 */
package org.thunderdog.challegram.util;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.os.Build;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.core.content.ContextCompat;

import org.thunderdog.challegram.unsorted.AppContext;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.util.Locale;

import me.vkryl.core.ArrayUtils;
import me.vkryl.core.StringUtils;

public final class LocalNetwork {
  private LocalNetwork () { }

  private static final String[] LOCAL_NAME_SUFFIXES = {
    ".local", ".lan", ".home", ".home.arpa", ".internal", ".localdomain"
  };
  private static final String[] LOOPBACK_NAMES = {
    "localhost", "localhost.localdomain", "ip6-localhost", "ip6-loopback"
  };

  public static boolean isAccessGranted () {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) {
      String permission = Manifest.permission.ACCESS_LOCAL_NETWORK;
      return ContextCompat.checkSelfPermission(AppContext.get(), permission) ==
        PackageManager.PERMISSION_GRANTED;
    }
    return true;
  }

  public static boolean isBlocked (@Nullable String server) {
    return new Check().isBlocked(server);
  }

  public static final class Check {
    private final boolean isEnforced =
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN && !isAccessGranted();
    private @Nullable ActiveNetwork network;

    public boolean isBlocked (@Nullable String server) {
      if (
        Build.VERSION.SDK_INT < Build.VERSION_CODES.CINNAMON_BUN ||
        !isEnforced ||
        StringUtils.isEmpty(server)
      ) {
        return false;
      }
      String host = server.startsWith("[") && server.endsWith("]") ?
        server.substring(1, server.length() - 1) :
        server;
      if (network == null) {
        network = new ActiveNetwork();
      }
      if (android.net.InetAddresses.isNumericAddress(host)) {
        return network.isLocal(android.net.InetAddresses.parseNumericAddress(host));
      }
      return isLocalName(host) && !network.isVpn();
    }
  }

  private static boolean isLocalName (String host) {
    // Not resolved here, so the provider's DNS never sees proxies that TDLib resolves by DoH
    String name = host.toLowerCase(Locale.ROOT);
    if (name.endsWith(".")) {
      name = name.substring(0, name.length() - 1);
    }
    if (ArrayUtils.contains(LOOPBACK_NAMES, name) || name.endsWith(".localhost")) {
      return false;
    }
    if (name.indexOf('.') == -1) {
      return true;
    }
    for (String suffix : LOCAL_NAME_SUFFIXES) {
      if (name.endsWith(suffix)) {
        return true;
      }
    }
    return false;
  }

  private static boolean isLocalRange (InetAddress address) {
    // "Local network definition" of Android
    if (address.isLinkLocalAddress() || address.isMulticastAddress()) {
      return true;
    }
    if (address instanceof Inet4Address) {
      byte[] bytes = address.getAddress();
      boolean isSharedAddressSpace = (bytes[0] & 0xff) == 100 && (bytes[1] & 0xc0) == 64;
      boolean isBroadcast = (bytes[0] & bytes[1] & bytes[2] & bytes[3]) == (byte) 0xff;
      return address.isSiteLocalAddress() || isSharedAddressSpace || isBroadcast;
    }
    return false;
  }

  @RequiresApi(Build.VERSION_CODES.CINNAMON_BUN)
  private static final class ActiveNetwork {
    private boolean isRead, isVpn;
    private @Nullable android.net.LinkProperties properties;

    boolean isLocal (InetAddress address) {
      if (address.isLoopbackAddress() || address.isAnyLocalAddress()) {
        return false;
      }
      boolean isLocalRange = isLocalRange(address);
      if (!isLocalRange && address instanceof Inet4Address) {
        return false;
      }
      read();
      android.net.RouteInfo route = properties != null ? findRoute(properties, address) : null;
      if (isVpn) {
        boolean isRoutedByVpn = route != null &&
          route.getType() == android.net.RouteInfo.RTN_UNICAST;
        return isLocalRange && !isRoutedByVpn;
      }
      boolean isOnLink = route != null && !route.isDefaultRoute() && !route.hasGateway();
      return isLocalRange || isOnLink;
    }

    boolean isVpn () {
      read();
      return isVpn;
    }

    private void read () {
      if (isRead) {
        return;
      }
      isRead = true;
      ConnectivityManager manager = (ConnectivityManager)
        AppContext.get().getSystemService(Context.CONNECTIVITY_SERVICE);
      android.net.Network network = manager != null ? manager.getActiveNetwork() : null;
      if (network != null) {
        properties = manager.getLinkProperties(network);
        android.net.NetworkCapabilities capabilities = manager.getNetworkCapabilities(network);
        isVpn = capabilities != null &&
          capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_VPN);
      }
    }

    private static @Nullable android.net.RouteInfo findRoute (
      android.net.LinkProperties properties,
      InetAddress address
    ) {
      android.net.RouteInfo bestRoute = null;
      for (android.net.RouteInfo route : properties.getRoutes()) {
        boolean isLonger = bestRoute == null ||
          route.getDestination().getPrefixLength() > bestRoute.getDestination().getPrefixLength();
        if (isLonger && route.matches(address)) {
          bestRoute = route;
        }
      }
      return bestRoute;
    }
  }
}
