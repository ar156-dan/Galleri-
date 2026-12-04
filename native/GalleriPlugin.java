package dk.ole.galleri;

import android.content.ContentUris;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;
import android.util.Base64;
import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;
import org.json.JSONArray;
import org.json.JSONObject;

@CapacitorPlugin(
  name = "Galleri",
  permissions = {
    @Permission(alias = "billeder", strings = { "android.permission.READ_MEDIA_IMAGES" })
  }
)
public class GalleriPlugin extends Plugin {

  @PluginMethod
  public void scan(PluginCall call){
    if (getPermissionState("billeder") != PermissionState.GRANTED){
      requestPermissionForAlias("billeder", call, "efterTilladelse");
      return;
    }
    hent(call);
  }

  @PermissionCallback
  public void efterTilladelse(PluginCall call){
    if (getPermissionState("billeder") == PermissionState.GRANTED) hent(call);
    else call.reject("Ingen adgang til billeder");
  }

  private void hent(PluginCall call){
    JSONArray arr = new JSONArray();
    String[] proj = {
      MediaStore.Images.Media._ID,
      MediaStore.Images.Media.DISPLAY_NAME,
      MediaStore.Images.Media.SIZE,
      MediaStore.Images.Media.DATE_ADDED
    };
    try (Cursor c = getContext().getContentResolver().query(
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI, proj, null, null,
        MediaStore.Images.Media.DATE_ADDED + " DESC")){
      if (c != null){
        while (c.moveToNext()){
          long id = c.getLong(0);
          JSONObject o = new JSONObject();
          o.put("uri", ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id).toString());
          o.put("navn", c.getString(1));
          o.put("stoerrelse", c.getLong(2));
          o.put("tid", c.getLong(3));
          arr.put(o);
          if (arr.length() >= 300) break;
        }
      }
    } catch (Exception e){
      call.reject(e.getClass().getSimpleName() + ": " + e.getMessage());
      return;
    }
    JSObject r = new JSObject();
    r.put("billeder", arr);
    call.resolve(r);
  }

@PluginMethod
  public void thumb(PluginCall call){
    String uriStr = call.getString("uri");
    int max = call.getInt("max", 400);
    try{
      Uri uri = Uri.parse(uriStr);
      android.graphics.Bitmap bmp = getContext().getContentResolver()
        .loadThumbnail(uri, new android.util.Size(max, max), null);
      java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
      bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, bo);
      bmp.recycle();
      JSObject r = new JSObject();
      r.put("data", Base64.encodeToString(bo.toByteArray(), Base64.NO_WRAP));
      call.resolve(r);
    }catch(Exception e){
      call.reject(e.getMessage());
    }
  }
  
  @PluginMethod
  public void laes(PluginCall call){
    String uriStr = call.getString("uri");
    try{
      Uri uri = Uri.parse(uriStr);
      java.io.InputStream in = getContext().getContentResolver().openInputStream(uri);
      java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
      byte[] buf = new byte[8192];
      int n;
      while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
      in.close();
      JSObject r = new JSObject();
      r.put("data", Base64.encodeToString(bo.toByteArray(), Base64.NO_WRAP));
      call.resolve(r);
    } catch (Exception e){
      call.reject(e.getClass().getSimpleName() + ": " + e.getMessage());
    }
  }
}
