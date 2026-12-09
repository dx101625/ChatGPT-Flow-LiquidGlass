package app.chatgpt.flow;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;

/** One-time import of the previous module's public, visual-only configuration. */
final class PreferenceMigration {
    private static final String DONE="legacy_import_checked";
    private static final String[] FLAGS={"enabled","ime_compat","glass_enabled","footer_frosted",
            FlowModule.HIGH_REFRESH_KEY,FlowModule.PERFORMANCE_MODE_KEY,GravityTilt.PREF_KEY};
    private static final String[] VALUES={"speed","strength","glass_blur","glass_tint",
            ComposerOptics.TRANSPARENCY_KEY,ComposerOptics.REFRACTION_KEY,
            ComposerOptics.DISPERSION_KEY,ComposerOptics.HIGHLIGHT_KEY};
    private static final int[] MIN={1,0,0,0,0,0,0,0},MAX={100,100,60,100,100,100,100,100};
    static void importOnce(Context context,SharedPreferences prefs){
        if(prefs.getBoolean(DONE,false))return;
        for(String key:FLAGS)if(prefs.contains(key)){prefs.edit().putBoolean(DONE,true).apply();return;}
        for(String key:VALUES)if(prefs.contains(key)){prefs.edit().putBoolean(DONE,true).apply();return;}
        SharedPreferences.Editor edit=prefs.edit();
        for (String source : new String[]{"local.chatgptflow.liquidglass", "io.github.northwolf8192.chatgptflow", "app.chatgpt.flow"}) {
            Uri uri = Uri.parse("content://" + source + ".settings/config");
            try (Cursor cursor = context.getContentResolver().query(uri, null, null, null, null)) {
                if (cursor == null || !cursor.moveToFirst()) continue;
                for(String key:FLAGS){int column=cursor.getColumnIndex(key);if(column>=0&&!cursor.isNull(column))edit.putBoolean(key,cursor.getInt(column)==1);}
                int liquidCol=cursor.getColumnIndex("liquid_glass");
                if(liquidCol>=0&&!cursor.isNull(liquidCol))edit.putBoolean(SettingsProvider.LIQUID_GLASS_PREF,cursor.getInt(liquidCol)==1);
                for(int i=0;i<VALUES.length;i++){int column=cursor.getColumnIndex(VALUES[i]);if(column>=0&&!cursor.isNull(column))edit.putInt(VALUES[i],Palette.clamp(cursor.getInt(column),MIN[i],MAX[i]));}
                break;
            } catch (RuntimeException ignored) {
                // Continue to the next source or keep the defaults.
            }
        }
        edit.putBoolean(DONE,true).apply();
    }
    private PreferenceMigration(){}
}
