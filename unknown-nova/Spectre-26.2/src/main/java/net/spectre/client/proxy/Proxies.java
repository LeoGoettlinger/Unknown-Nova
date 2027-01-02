package net.spectre.client.proxy;

import com.google.common.net.InetAddresses;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
public final class Proxies {
   private static final Logger LOGGER = LoggerFactory.getLogger("Unknown Nova");
   private static final Proxies INSTANCE = new Proxies();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final int CONFIG_VERSION = 3;
   private static final Pattern IPV4 = Pattern.compile("\\d{1,3}(?:\\.\\d{1,3}){3}");
   private static final Pattern HOST_NAME = Pattern.compile("[A-Za-z0-9_-]+(?:\\.[A-Za-z0-9_-]+)*");
   private final List<Proxy> proxies = new CopyOnWriteArrayList<>();
   private final List<Proxy> view = Collections.unmodifiableList(this.proxies);
   private volatile boolean loaded;
   private boolean readOnly;
   private final Path storagePath;
   private final net.spectre.client.security.ProtectedCredentialFiles credentialFiles;
   private volatile String storageStatus = net.spectre.client.security.PrivacyPolicy.PROXY_NOTICE;

   public String storageStatus() { return this.storageStatus; }

   private Proxies() { this(null); }

   /** Isolated store for disposable persistence tests; normal singleton uses NovaPaths. */
   private Proxies(Path storagePath) { this(storagePath, net.spectre.client.security.ProtectedCredentialFiles.system()); }

   private Proxies(Path storagePath, net.spectre.client.security.ProtectedCredentialFiles credentialFiles) {
      this.storagePath = storagePath;
      this.credentialFiles = credentialFiles;
   }

   public static Proxies get() {
      return INSTANCE;
   }

   public List<Proxy> list() {
      this.ensureLoaded();
      return this.view;
   }

   public Proxy enabled() {
      this.ensureLoaded();

      for (Proxy proxy : this.proxies) {
         if (proxy.enabled) {
            return proxy;
         }
      }

      return null;
   }

   public synchronized void setEnabled(Proxy proxy, boolean on) {
      this.ensureLoaded();
      if (this.proxies.contains(proxy)) {
         if (on) {
            if (!proxy.isValid()) {
               return;
            }

            for (Proxy other : this.proxies) {
               other.enabled = other == proxy;
            }
         } else {
            proxy.enabled = false;
         }

         this.save();
      }
   }

   public synchronized void remove(Proxy proxy) {
      this.ensureLoaded();
      if (this.proxies.remove(proxy)) {
         this.save();
      }
   }

   public synchronized void removeAll(Collection<Proxy> gone) {
      this.ensureLoaded();
      if (this.proxies.removeAll(Set.copyOf(gone))) {
         this.save();
      }
   }

   public synchronized void checked() {
      this.ensureLoaded();
      this.save();
   }

   public synchronized int importText(String text) {
      this.ensureLoaded();
      if (text != null && !text.isBlank()) {
         Set<String> known = new HashSet<>();

         for (Proxy proxy : this.proxies) {
            known.add(key(proxy));
         }

         List<Proxy> found = new ArrayList<>();

         for (String line : text.split("\\R")) {
            Proxy proxy = parseLine(line);
            if (proxy != null && known.add(key(proxy))) {
               found.add(proxy);
            }
         }

         if (found.isEmpty()) {
            return 0;
         } else {
            this.proxies.addAll(found);
            this.save();
            return found.size();
         }
      } else {
         return 0;
      }
   }

   synchronized Proxy enabledCopy() {
      Proxy proxy = this.enabled();
      return proxy == null ? null : proxy.copy();
   }

   private void keepOneEnabled() {
      Proxy keep = null;

      for (Proxy proxy : this.proxies) {
         if (keep == null && proxy.enabled && proxy.isValid()) {
            keep = proxy;
         }
      }

      for (Proxy proxyx : this.proxies) {
         proxyx.enabled = proxyx == keep;
      }
   }

   private static String key(Proxy proxy) {
      return proxy.displayAddress().toLowerCase(Locale.ROOT);
   }

   static Proxy parseLine(String line) {
      String rest = line == null ? "" : line.strip();
      if (!rest.isEmpty() && !rest.startsWith("#")) {
         ProxyType type = ProxyType.SOCKS5;
         int scheme = rest.indexOf("://");
         if (scheme >= 0) {
            type = ProxyType.parse(rest.substring(0, scheme));
            if (type == null) {
               return null;
            }

            rest = rest.substring(scheme + 3);
            if (rest.endsWith("/")) {
               rest = rest.substring(0, rest.length() - 1);
            }
         }

         String username = "";
         String password = "";
         int at = rest.lastIndexOf(64);
         boolean uriLogin = at >= 0;
         if (uriLogin) {
            String login = rest.substring(0, at);
            rest = rest.substring(at + 1);
            int colon = login.indexOf(58);
            username = colon < 0 ? login : login.substring(0, colon);
            password = colon < 0 ? "" : login.substring(colon + 1);
         }

         String host;
         if (rest.startsWith("[")) {
            int close = rest.indexOf(93);
            if (close < 0 || close + 1 >= rest.length() || rest.charAt(close + 1) != ':') {
               return null;
            }

            host = rest.substring(1, close);
            rest = rest.substring(close + 2);
         } else {
            int colon = rest.indexOf(58);
            if (colon < 0) {
               return null;
            }

            host = rest.substring(0, colon);
            rest = rest.substring(colon + 1);
         }

         String[] parts = rest.split(":", 3);
         int port = parsePort(parts[0]);
         host = normalizeHost(host);
         if (port >= 0 && host != null) {
            if (parts.length > 1) {
               if (uriLogin || parts[1].isEmpty()) {
                  return null;
               }

               username = parts[1];
               password = parts.length > 2 ? parts[2] : "";
            }

            Proxy proxy = new Proxy();
            proxy.type = type;
            proxy.address = host;
            proxy.port = port;
            proxy.username = username;
            proxy.password = password;
            proxy.name = proxy.displayAddress();
            return proxy;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static int parsePort(String text) {
      if (!text.isEmpty() && text.length() <= 5) {
         for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) < '0' || text.charAt(i) > '9') {
               return -1;
            }
         }

         int port = Integer.parseInt(text);
         return port >= 1 && port <= 65535 ? port : -1;
      } else {
         return -1;
      }
   }

   private static String normalizeHost(String host) {
      if (IPV4.matcher(host).matches()) {
         StringBuilder plain = new StringBuilder();

         for (String octet : host.split("\\.")) {
            int value = Integer.parseInt(octet);
            if (value > 255) {
               return null;
            }

            if (!plain.isEmpty()) {
               plain.append('.');
            }

            plain.append(value);
         }

         return plain.toString();
      } else if (host.indexOf(58) >= 0) {
         return InetAddresses.isInetAddress(host) ? host : null;
      } else {
         return HOST_NAME.matcher(host).matches() ? host : null;
      }
   }

   private void ensureLoaded() {
      if (!this.loaded) {
         this.load();
      }
   }

   private synchronized void load() {
      if (this.loaded) return;
      boolean migrate = false;
      List<Proxy> saved = new ArrayList<>();
      try {
         Path path = configPath();
         if (Files.exists(path, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            var stored = this.credentialFiles.read(path);
            JsonObject root = JsonParser.parseString(stored.text()).getAsJsonObject();
            migrate = !stored.protectedAtRest();
            int version = integer(root, "version");
            if (version < 1 || version > CONFIG_VERSION || !root.has("proxies") || !root.get("proxies").isJsonArray())
               throw new IllegalArgumentException("Unsupported proxy format");
            for (JsonElement element : root.getAsJsonArray("proxies")) {
               if (!element.isJsonObject()) throw new IllegalArgumentException("Unsupported proxy entry");
               saved.add(readEntry(element.getAsJsonObject()));
            }
         }
      } catch (RuntimeException | IOException failure) {
         saved.clear();
         this.readOnly = true;
         this.storageStatus = "Proxy file could not be read; original preserved, saving blocked. Unlock OS vault/check file and restart.";
         LOGGER.warn("[Nova] Proxy list unavailable; original preserved (contents not logged)");
      }
      this.proxies.addAll(saved);
      this.keepOneEnabled();
      this.loaded = true;
      if (migrate && !this.readOnly) this.save();
   }

   private static Proxy readEntry(JsonObject json) {
      Proxy proxy = new Proxy();
      proxy.name = string(json, "name");
      ProxyType type = ProxyType.parse(string(json, "type"));
      if (type == null) throw new IllegalArgumentException("Unknown proxy type");
      proxy.type = type;
      proxy.address = normalizeHost(string(json, "address").trim());
      proxy.port = integer(json, "port");
      if (proxy.address == null || proxy.port < 1 || proxy.port > 65535)
         throw new IllegalArgumentException("Invalid proxy address or port");
      proxy.username = string(json, "username");
      proxy.password = string(json, "password");
      proxy.enabled = json.get("enabled") instanceof JsonPrimitive flag && flag.isBoolean() && flag.getAsBoolean();
      if (json.get("ping") instanceof JsonPrimitive ping && ping.isNumber()) {
         proxy.ping = Math.max(-1, ping.getAsInt());
      }

      return proxy;
   }

   private static String string(JsonObject json, String key) {
      return json.get(key) instanceof JsonPrimitive value ? value.getAsString() : "";
   }

   private static int integer(JsonObject json, String key) {
      return json.get(key) instanceof JsonPrimitive value && value.isNumber() ? value.getAsInt() : 0;
   }

   private void save() {
      if (!this.readOnly) {
         JsonObject root = new JsonObject();
         root.addProperty("version", CONFIG_VERSION);
         root.addProperty("credentialStorage", "os-vault-aes256gcm");
         JsonArray list = new JsonArray();

         for (Proxy proxy : this.proxies) {
            JsonObject entry = net.spectre.client.security.CredentialMetadata.proxy(
               proxy.name, (proxy.type == null ? ProxyType.SOCKS5 : proxy.type).name(), proxy.address,
               proxy.port, proxy.username, proxy.password, proxy.enabled, proxy.ping);
            if (entry != null) list.add(entry);
         }

         root.add("proxies", list);
         try {
            this.credentialFiles.write(configPath(), GSON.toJson(root));
            this.storageStatus = net.spectre.client.security.PrivacyPolicy.PROXY_NOTICE;
         } catch (RuntimeException | IOException var11) {
            this.storageStatus = "NOT SAVED: unlock OS vault/check file permissions and restart. Previous proxy file preserved.";
            LOGGER.warn("[Nova] Proxy persistence failed; previous file preserved (contents not logged)");
         }
      }
   }

   private Path configPath() {
      return this.storagePath != null ? this.storagePath : net.spectre.client.security.NovaPaths.config("proxies.json");
   }
}
