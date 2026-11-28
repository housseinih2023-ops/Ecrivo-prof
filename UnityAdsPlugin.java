package cm.ecrivo.app;

import android.app.Activity;

import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.unity3d.ads.UnityAds;
import com.unity3d.ads.UnityAdsShowOptions;
import com.unity3d.ads.UnityAdsLoadOptions;
import com.unity3d.ads.IUnityAdsInitializationListener;
import com.unity3d.ads.IUnityAdsLoadListener;
import com.unity3d.ads.IUnityAdsShowListener;

@CapacitorPlugin(name = "UnityAds")
public class UnityAdsPlugin extends Plugin {
    private static final String GAME_ID = "800451714";
    private static final String REWARDED_PLACEMENT = "BP_Rewarded_Android";
    private static final String INTERSTITIAL_PLACEMENT = "BP_Interstitial_Android";

    @PluginMethod
    public void initialize(PluginCall call) {
        boolean testMode = call.getBoolean("testMode", true);
        if (UnityAds.isInitialized()) {
            call.resolve();
            return;
        }
        UnityAds.initialize(getContext(), GAME_ID, testMode, new IUnityAdsInitializationListener() {
            @Override public void onInitializationComplete() { call.resolve(); }
            @Override public void onInitializationFailed(UnityAds.UnityAdsInitializationError error, String message) {
                call.reject("Unity Ads initialization failed: " + error + " - " + message);
            }
        });
    }

    @PluginMethod
    public void showRewarded(PluginCall call) {
        show(call, call.getString("placementId", REWARDED_PLACEMENT), true);
    }

    @PluginMethod
    public void showInterstitial(PluginCall call) {
        show(call, call.getString("placementId", INTERSTITIAL_PLACEMENT), false);
    }

    private void show(PluginCall call, String placementId, boolean rewarded) {
        if (!UnityAds.isInitialized()) {
            call.reject("Unity Ads is not initialized");
            return;
        }
        if (placementId == null || placementId.trim().isEmpty()) {
            call.reject("Missing Unity Ads placement ID");
            return;
        }
        UnityAds.load(placementId, new UnityAdsLoadOptions(), new IUnityAdsLoadListener() {
            @Override public void onUnityAdsAdLoaded(String loadedPlacement) {
                Activity activity = getActivity();
                if (activity == null) {
                    call.reject("No active Android activity");
                    return;
                }
                activity.runOnUiThread(() -> UnityAds.show(activity, loadedPlacement, new UnityAdsShowOptions(), new IUnityAdsShowListener() {
                    @Override public void onUnityAdsShowFailure(String id, UnityAds.UnityAdsShowError error, String message) {
                        call.reject("Unity Ads show failed: " + error + " - " + message);
                    }
                    @Override public void onUnityAdsShowStart(String id) { }
                    @Override public void onUnityAdsShowClick(String id) { }
                    @Override public void onUnityAdsShowComplete(String id, UnityAds.UnityAdsShowCompletionState state) {
                        com.getcapacitor.JSObject result = new com.getcapacitor.JSObject();
                        result.put("completed", state == UnityAds.UnityAdsShowCompletionState.COMPLETED);
                        result.put("rewarded", rewarded && state == UnityAds.UnityAdsShowCompletionState.COMPLETED);
                        call.resolve(result);
                    }
                }));
            }
            @Override public void onUnityAdsFailedToLoad(String id, UnityAds.UnityAdsLoadError error, String message) {
                call.reject("Unity Ads load failed: " + error + " - " + message);
            }
        });
    }
}
