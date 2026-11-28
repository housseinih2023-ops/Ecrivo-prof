package cm.ecrivo.app;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;

import androidx.activity.result.ActivityResult;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.ActivityCallback;
import com.getcapacitor.annotation.CapacitorPlugin;

import java.io.OutputStream;

/**
 * save   : enregistre dans Téléchargements/Ecrivo (visible dans le gestionnaire de fichiers, Android 10+).
 * saveAs : ouvre le sélecteur Android pour choisir le dossier et le nom du fichier.
 */
@CapacitorPlugin(name = "SaveFile")
public class SaveFilePlugin extends Plugin {

    private byte[] pending;

    @PluginMethod
    public void save(PluginCall call) {
        String name = call.getString("name");
        String mime = call.getString("mime", "application/octet-stream");
        String data = call.getString("data");
        if (name == null || data == null) {
            call.reject("Paramètres manquants");
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            call.reject("Version d'Android trop ancienne pour l'enregistrement direct");
            return;
        }
        try {
            byte[] bytes = Base64.decode(data, Base64.DEFAULT);
            ContentResolver resolver = getContext().getContentResolver();
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            values.put(MediaStore.MediaColumns.MIME_TYPE, mime);
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Ecrivo");
            Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) {
                call.reject("Création du fichier impossible");
                return;
            }
            OutputStream out = resolver.openOutputStream(uri);
            if (out == null) {
                call.reject("Ouverture du fichier impossible");
                return;
            }
            try {
                out.write(bytes);
            } finally {
                out.close();
            }
            JSObject ret = new JSObject();
            ret.put("where", "Téléchargements/Ecrivo");
            call.resolve(ret);
        } catch (Exception e) {
            call.reject(e.getMessage() == null ? "Erreur d'enregistrement" : e.getMessage());
        }
    }

    @PluginMethod
    public void saveAs(PluginCall call) {
        String name = call.getString("name");
        String mime = call.getString("mime", "application/octet-stream");
        String data = call.getString("data");
        if (name == null || data == null) {
            call.reject("Paramètres manquants");
            return;
        }
        try {
            pending = Base64.decode(data, Base64.DEFAULT);
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType(mime);
            intent.putExtra(Intent.EXTRA_TITLE, name);
            startActivityForResult(call, intent, "saveAsResult");
        } catch (Exception e) {
            pending = null;
            call.reject(e.getMessage() == null ? "Erreur d'enregistrement" : e.getMessage());
        }
    }

    @ActivityCallback
    private void saveAsResult(PluginCall call, ActivityResult result) {
        if (call == null) {
            pending = null;
            return;
        }
        if (result == null || result.getResultCode() != Activity.RESULT_OK
                || result.getData() == null || result.getData().getData() == null) {
            pending = null;
            call.reject("cancelled");
            return;
        }
        try {
            Uri uri = result.getData().getData();
            OutputStream out = getContext().getContentResolver().openOutputStream(uri, "w");
            if (out == null) {
                pending = null;
                call.reject("Ouverture du fichier impossible");
                return;
            }
            try {
                out.write(pending);
            } finally {
                out.close();
            }
            pending = null;
            JSObject ret = new JSObject();
            ret.put("where", "choisi");
            call.resolve(ret);
        } catch (Exception e) {
            pending = null;
            call.reject(e.getMessage() == null ? "Erreur d'enregistrement" : e.getMessage());
        }
    }
}
