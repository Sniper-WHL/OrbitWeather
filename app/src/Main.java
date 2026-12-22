package dev.orbitweather.coast;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.*;
import android.util.Log;
import android.view.*;
import android.widget.Toast;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class Main extends Activity {
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final ExecutorService pool=Executors.newFixedThreadPool(2);
    private SharedPreferences prefs;
    Dashboard screen;
    Weather weather;
    int city,generation;
    boolean offline,loading,active;
    boolean motion,seconds,awake,nightDim;
    private long nextLoad=0,lastRequest=-10000;
    private float dim=-3;
    private final Runnable poll=new Runnable(){
        public void run(){
            if(!active)return;
            if(!loading&&SystemClock.elapsedRealtime()>=nextLoad)refresh();
            handler.postDelayed(this,15000);
        }
    };
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        prefs=getSharedPreferences("coast",0);
        city=prefs.getInt("place",0);
        if(city<0||city>=Weather.PLACES.length)city=0;
        motion=prefs.getBoolean("motion",true);
        seconds=prefs.getBoolean("seconds",false);
        awake=prefs.getBoolean("awake",true);
        nightDim=prefs.getBoolean("dim",true);
        if(Build.VERSION.SDK_INT>=28){
            WindowManager.LayoutParams p=getWindow().getAttributes();
            p.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(p);
        }
        showFullScreen();loadCached();
        screen=new Dashboard(this);
        setContentView(screen);
        keep();
    }
    void keep(){
        if(awake)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
    void weatherCredits(){
        new AlertDialog.Builder(this)
            .setTitle("Open-Meteo  ·  CC BY 4.0")
            .setMessage("天气预报由 Open-Meteo 提供。温度取整，风速换算为风级，天气代码转为中文和图标，时间采用北京时间。")
            .setPositiveButton("Open-Meteo ↗",(dialog,button)->openLink("https://open-meteo.com/"))
            .setNeutralButton("CC BY 4.0 ↗",(dialog,button)->openLink("https://creativecommons.org/licenses/by/4.0/"))
            .setNegativeButton("关闭",null).show();
    }
    private void openLink(String url){
        try{
            startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));
        }catch(ActivityNotFoundException | SecurityException e){
            Toast.makeText(this,url,Toast.LENGTH_LONG).show();
        }
    }
    void brightness(int minute){
        boolean low=nightDim&&(minute<390||minute>=22*60);
        float val=low&&screen.page==0?.08f:WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
        if(val!=dim){
            dim=val;
            WindowManager.LayoutParams p=getWindow().getAttributes();
            p.screenBrightness=val;getWindow().setAttributes(p);
        }
    }
    void save(){
        prefs.edit().putInt("place",city).putBoolean("motion",motion).putBoolean("seconds",seconds)
             .putBoolean("awake",awake).putBoolean("dim",nightDim).apply();
        keep();screen.change();
    }
    void select(int i){
        if(i==city)return;
        city=i;generation++;loading=false;offline=false;lastRequest=-10000;
        loadCached();save();refresh();
    }
    void loadCached(){
        weather=null;
        try{
            String raw=prefs.getString("data_"+city,null);
            if(raw!=null){
                weather=new Weather(city,raw,prefs.getLong("saved_"+city,0));
                long age=System.currentTimeMillis()-weather.saved;
                if(age<0||age>86400000)weather=null;
            }
        }catch(Exception ignored){}
        nextLoad=0;
        if(weather!=null){
            long age=System.currentTimeMillis()-weather.saved;
            if(age<900000)nextLoad=SystemClock.elapsedRealtime()+900000-age;
        }
    }
    void refresh(){
        if(loading||SystemClock.elapsedRealtime()-lastRequest<4000)return;
        lastRequest=SystemClock.elapsedRealtime();
        final int id=++generation;
        final int place=city;
        loading=true;screen.change();
        pool.submit(()->{
            try{
                final String data=Weather.get(place);
                final Weather w=new Weather(place,data,System.currentTimeMillis());
                handler.post(()->{
                    if(id!=generation||isDestroyed())return;
                    weather=w;offline=false;loading=false;nextLoad=SystemClock.elapsedRealtime()+900000;
                    prefs.edit().putString("data_"+place,data).putLong("saved_"+place,w.saved).apply();
                    screen.change();
                });
            }catch(Exception e){
                Log.w("OrbitWeather","Weather request failed: "+e.getClass().getSimpleName()+" "+e.getMessage());
                handler.post(()->{
                    if(id!=generation||isDestroyed())return;
                    offline=true;loading=false;nextLoad=SystemClock.elapsedRealtime()+90000;
                    screen.change();
                });
            }
        });
    }
    void showFullScreen(){
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus)showFullScreen();}
    @Override public void onResume(){
        super.onResume();active=true;showFullScreen();handler.removeCallbacks(poll);handler.post(poll);
        screen.change();
    }
    @Override public void onPause(){active=false;handler.removeCallbacks(poll);super.onPause();}
    @Override public void onDestroy(){generation++;handler.removeCallbacksAndMessages(null);pool.shutdownNow();super.onDestroy();}
    @Override public void onBackPressed(){if(!screen.back())super.onBackPressed();}
}
