package dev.karma.etchedtweaks.mixin.etched;

import com.google.gson.JsonObject;
import dev.karma.etchedtweaks.compat.etched.SoundCloudAudio;
import gg.moonflower.etched.api.record.TrackData;
import gg.moonflower.etched.api.sound.download.SoundDownloadSource;
import gg.moonflower.etched.api.util.DownloadProgressListener;
import gg.moonflower.etched.common.sound.download.SourceRequest;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.io.*;
import java.net.*;
import java.nio.file.Files;
import java.util.List;

@Pseudo
@Mixin(targets = "gg.moonflower.etched.common.sound.download.SoundCloudSource", remap = false)
public abstract class SoundCloudSourceMixin implements dev.karma.etchedtweaks.compat.etched.SoundCloudDuration {
    @Inject(method = "isValidUrl", at = @At("HEAD"), cancellable = true)
    private void etchedtweaks$validateHost(String url, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(SoundCloudAudio.isSoundCloud(url));
    }
    @Shadow private InputStream get(String url, DownloadProgressListener listener, Proxy proxy, int attempt, boolean auth) throws IOException { throw new AssertionError(); }
    @Shadow private <T> T resolve(String url, DownloadProgressListener listener, Proxy proxy, SourceRequest<T> request) throws IOException, URISyntaxException { throw new AssertionError(); }

    // The newer source preserves the supplied URL, including SoundCloud share-link hosts.
    @Inject(method = "resolve", at = @At("HEAD"), cancellable = true)
    private <T> void etchedtweaks$preserveUrl(String url, DownloadProgressListener listener, Proxy proxy, SourceRequest<T> request, CallbackInfoReturnable<T> cir) throws IOException, URISyntaxException {
        try (InputStream stream = get("https://api-v2.soundcloud.com/resolve?url=" + URLEncoder.encode(url, java.nio.charset.StandardCharsets.UTF_8), listener, proxy, 0, true);
             InputStreamReader reader = new InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8)) {
            JsonObject json = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
            String kind = json.get("kind").getAsString();
            if (!kind.equals("track") && !kind.equals("playlist")) throw new IOException("URL is not a track or album");
            if (kind.equals("track") && !json.get("streamable").getAsBoolean()) throw new IOException("URL is not streamable");
            if (kind.equals("playlist") && !json.get("is_album").getAsBoolean()) throw new IOException("URL is not a track or album");
            cir.setReturnValue(request.process(json));
        }
    }

    @Override public long etchedtweaks$duration(String url, Proxy proxy) throws IOException {
        try { return resolve(url, null, proxy, json -> json.has("duration") ? json.get("duration").getAsLong() : 0L); }
        catch (URISyntaxException error) { throw new IOException("Invalid SoundCloud media URI", error); }
    }

    @Redirect(method = "get", at = @At(value = "INVOKE", target = "Ljava/net/URL;openConnection(Ljava/net/Proxy;)Ljava/net/URLConnection;"))
    private URLConnection etchedtweaks$timeouts(URL url, Proxy proxy) throws IOException {
        URLConnection connection = url.openConnection(proxy);
        connection.setConnectTimeout(15000); connection.setReadTimeout(30000); return connection;
    }

    @Inject(method = "resolveUrl(Ljava/lang/String;Lgg/moonflower/etched/api/util/DownloadProgressListener;Ljava/net/Proxy;)Ljava/util/List;", at = @At("HEAD"), cancellable = true)
    private void etchedtweaks$selectCodec(String url, DownloadProgressListener listener, Proxy proxy, CallbackInfoReturnable<List<URL>> cir) throws IOException, URISyntaxException {
        cir.setReturnValue(resolve(url, listener, proxy, json ->
                SoundCloudAudio.resolve(json, (endpoint, auth) -> get(endpoint, null, proxy, 0, auth))));
    }

    // EtchingMenu awaits this future before publishing its result slot. A metadata-only success is insufficient.
    @Inject(method = "resolveTracks(Ljava/lang/String;Lgg/moonflower/etched/api/util/DownloadProgressListener;Ljava/net/Proxy;)Ljava/util/List;", at = @At("RETURN"))
    private void etchedtweaks$validateBeforeEtching(String url, DownloadProgressListener listener, Proxy proxy, CallbackInfoReturnable<List<TrackData>> cir) throws IOException, URISyntaxException {
        List<TrackData> tracks = cir.getReturnValue();
        for (int i = tracks.size() > 1 ? 1 : 0; i < tracks.size(); i++) {
            String track = tracks.get(i).url();
            long duration = etchedtweaks$duration(track, proxy);
            Files.deleteIfExists(SoundCloudAudio.download(((SoundDownloadSource) this).resolveUrl(track, listener, proxy), proxy, duration));
        }
    }
}
