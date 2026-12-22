package dev.orbitweather.coast;

import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import java.time.*;
import java.util.Locale;
import static dev.orbitweather.coast.Weather.*;
import static dev.orbitweather.coast.Pixels.W;
import static dev.orbitweather.coast.Pixels.H;

final class Dashboard extends View {
    private final Main host;
    private final Coast scene=new Coast();
    private final Bitmap base=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);
    private final Canvas layer=new Canvas(base);
    private final Paint brush=new Paint(),blit=new Paint();
    private final RectF dest=new RectF();
    private final int INK=0xff14213d, FG=0xfffff7dc, HI=0xffffd278, PALE=0xffb5dcf6, AQUA=0xff87e1e0, PINK=0xffff9a94;
    private int painted=-9999,preview=0;
    private int activeDay,minute,frame;
    private final long harborStart=SystemClock.uptimeMillis();
    int page=0;
    private float startX,startY;
    private LocalDateTime now;
    private Weather wx;
    private final int weatherInfoAction;
    private static final int HOME_INFO_X=304,HOME_INFO_Y=201,FORECAST_INFO_X=145,FORECAST_INFO_Y=27;
    private boolean nocturne;
    private final int[] sceneCodes={0,2,3,61,95,45,71,0,0,3,63};
    private final String[] sceneNames={"晴空","多云","阴天","下雨","雷雨","薄雾","飘雪","晚霞","星夜","阴夜","夜雨"};
    Dashboard(Main a){
        super(a);host=a;
        weatherInfoAction=getResources().getIdentifier("weather_info","id",a.getPackageName());
        brush.setTypeface(Typeface.createFromAsset(a.getAssets(),"fusion-pixel-12px-monospaced-zh_hans.ttf"));
        brush.setAntiAlias(false);brush.setHinting(Paint.HINTING_OFF);brush.setSubpixelText(false);
        blit.setAntiAlias(false);blit.setFilterBitmap(false);
        setClickable(true);setFocusable(true);
        setContentDescription("像素天气钟。点城市切换地点，点时间显示秒数，点天气查看预报，点右上角设置，点右侧海面泛起涟漪。");
    }
    void change(){painted=-9999;invalidate();}
    private static double clamp(double n){return Math.max(0,Math.min(1,n));}
    private void lighting(int rise,int set,int code){
        int kind=Weather.kind(code);
        int delta=Math.min(minute-rise,set-minute);
        double gold=clamp((77-delta)/64.);
        double night=clamp((-delta+4)/43.);
        int height=109-(int)(61*clamp(delta/160.));
        if(delta<0)height=109+(int)(delta*-.42);
        if(night>.50)height=52;
        if(page==4){
            kind=Weather.kind(sceneCodes[preview]);
            gold=preview==7?1:0;night=preview>=8?1:0;height=preview==7?103:53;
        }
        nocturne=night>.50;
        int signature=kind*1000000+(int)(gold*60)*10000+(int)(night*60)*150+height;
        if(painted!=signature){
            scene.paint(kind,gold,night,height);painted=signature;
        }
    }
    @Override protected void onDraw(Canvas c){
        long ms=System.currentTimeMillis(),mono=SystemClock.uptimeMillis();
        now=LocalDateTime.ofInstant(Instant.ofEpochMilli(ms),ZONE);
        minute=now.getHour()*60+now.getMinute();
        wx=host.weather;
        if(wx!=null&&(!wx.usable(now)||ms-wx.saved>86400000))wx=null;
        activeDay=wx==null?0:wx.day(now);
        int rise=wx==null?390:wx.rise[activeDay],set=wx==null?1110:wx.set[activeDay];
        lighting(rise,set,wx==null?2:wx.code);
        boolean animate=host.motion&&(page==0||page==4);
        frame=animate?(int)(((mono-harborStart)/100)%8640000L):36;
        scene.harbor.breeze(wx==null?2:wx.level,wx==null?-1:wx.drift);
        scene.frame(frame);
        if(page==0||page==4)homeArt();
        base.setPixels(scene.pix,0,W,0,0,W,H);
        if(page==0||page==4)homeLabels();
        else{
            layer.drawColor(0x99091026);
            if(page==1)forecast();
            if(page==2)settings();
            if(page==3)cities();
        }
        dest.set(0,0,getWidth(),getHeight());
        c.drawBitmap(base,null,dest,blit);
        if(page==0||page==2)host.brightness(minute);
        if(host.active){
            long delay=animate?100-(mono%100):
                (host.seconds||host.loading||page!=0)?1000-ms%1000:Math.min(10000,60000-ms%60000);
            postInvalidateDelayed(Math.max(25,delay));
        }
    }
    void rect(int x,int y,int w,int h,int color){
        brush.setColor(color);layer.drawRect(x,y,x+w,y+h,brush);
    }
    void panel(int x,int y,int w,int h,int color){
        rect(x+3,y,w-6,h,color);rect(x+1,y+1,2,h-2,color);rect(x+w-3,y+1,2,h-2,color);
        rect(x,y+3,1,h-6,color);rect(x+w-1,y+3,1,h-6,color);
    }
    void text(String str,int x,int y,int size,int color,boolean center,boolean shade){
        brush.setTextSize(size);brush.setTextAlign(center?Paint.Align.CENTER:Paint.Align.LEFT);
        int px=center?x-Math.round(brush.measureText(str)*.5f):x;
        brush.setTextAlign(Paint.Align.LEFT);
        int py=y+size/3;
        if(shade){
            brush.setColor(0xff172848);
            layer.drawText(str,px-1,py,brush);layer.drawText(str,px+1,py,brush);
            layer.drawText(str,px,py-1,brush);layer.drawText(str,px,py+1,brush);
            layer.drawText(str,px+1,py+2,brush);
        }
        brush.setColor(color);layer.drawText(str,px,py,brush);
    }
    void label(String s,int x,int y,int c){text(s,x,y,12,c,true,false);}
    void left(String s,int x,int y,int c){text(s,x,y,12,c,false,false);}
    void hud(String s,int x,int y,int c){text(s,x,y,12,c,false,true);}
    // Small pixel "i" in the existing data strip. The tap target is 29 x 29.
    void infoIcon(int x,int y){
        panel(x-5,y-5,11,11,PALE);
        panel(x-4,y-4,9,9,INK);
        rect(x,y-3,1,1,FG);
        rect(x-1,y-1,2,1,FG);
        rect(x,y,1,2,FG);
        rect(x-1,y+2,3,1,FG);
    }
    boolean hasInfo(){return wx!=null&&(page==0||page==1);}
    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo node){
        super.onInitializeAccessibilityNodeInfo(node);
        if(hasInfo())node.addAction(new AccessibilityNodeInfo.AccessibilityAction(weatherInfoAction,"查看 Open-Meteo 天气数据许可"));
    }
    @Override public boolean performAccessibilityAction(int action,android.os.Bundle args){
        if(action==weatherInfoAction&&hasInfo()){host.weatherCredits();return true;}
        return super.performAccessibilityAction(action,args);
    }
    void homeArt(){
        Marks.clock(scene,29,47,now.getHour(),now.getMinute());
        Marks.draw(scene,34,26,Marks.PIN,1,0x1b2340,0xff7763,0xffdfa9,0xfff6d9);
        if(page==4)return;
        // Ten pixel glyph with no backing panel; its touch area is intentionally much larger.
        Marks.draw(scene,457,18,Marks.GEAR,1,0,0x192a48);
        Marks.draw(scene,457,17,Marks.GEAR,1,0,0xffefc9);
        if(wx!=null){
            Marks.weather(scene,45,148,Weather.kind(wx.code),nocturne,2);
            Marks.draw(scene,33,201,Marks.THERM,1,0,0xffe5b2,0xff8271);
            Marks.draw(scene,121,201,Marks.DROP,1,0,0x549ee2,0x6eccff,0xf3fdff);
            Marks.draw(scene,209,201,Marks.BREEZE,1,0,0x90dfc9);
        }
    }
    void homeLabels(){
        String location=PLACES[host.city];
        hud(location,45,25,FG);
        int arrow=45+location.length()*12+5;
        for(int i=0;i<3;i++){rect(arrow+i,25+i,5-i*2,1,INK);rect(arrow+i,24+i,5-i*2,1,HI);}
        rect(94,20,1,11,0x99e2ecff);
        hud(now.getMonthValue()+"月"+now.getDayOfMonth()+"日",107,25,FG);
        hud(dow(now.toLocalDate()),175,25,FG);
        if(host.seconds)text(pad(now.getSecond()),252,104,12,HI,false,true);
        if(page==4){
            panel(124,182,230,29,INK);
            label("◀",140,196,HI);label(sceneNames[preview],186,196,FG);label("▶",232,196,HI);
            rect(250,189,1,14,0xff41618c);label("返回实况",301,196,AQUA);
            return;
        }
        if(wx==null){
            hud(host.loading?"正在获取天气…":"暂无天气  ·  点击重试",30,148,FG);
            left("点天气查看预报   齿轮键打开设置",29,201,PALE);
            return;
        }
        text(temp(wx.temp),69,147,24,FG,false,true);
        int x=wx.temp<=-10?132:wx.temp<0?120:wx.temp<10?103:115;
        String desc=Weather.desc(wx.code);
        int size=desc.length()<=2?24:12;
        text(desc,x,147,size,FG,false,true);
        x+=desc.length()*size+13;
        hud("↑"+temp(wx.hi[activeDay]),x,141,0xffffd289);
        hud("↓"+temp(wx.lo[activeDay]),x,155,0xffc0edff);
        if(host.offline||wx.stale(now)){
            String t=(now.toLocalDate().equals(wx.observed.toLocalDate())?"":"昨日")+wx.observed.format(HM);
            hud((host.offline?"离线 ":"缓存 ")+t,238,25,FG);
        }
        left("体感 "+temp(wx.feel),44,201,FG);
        left("湿度 "+wx.humidity+"%",132,201,FG);
        left(wx.wind+" "+wx.level+"级",222,201,FG);
        infoIcon(HOME_INFO_X,HOME_INFO_Y);
        rect(104,196,1,10,0x884b6a97);rect(192,196,1,10,0x884b6a97);
    }
    private final Pixels icon=new Pixels();
    void tiny(int x,int y,int code,boolean night){
        for(int j=0;j<24;j++)java.util.Arrays.fill(icon.pix,j*W,j*W+24,0);
        Marks.weather(icon,12,12,Weather.kind(code),night,1);
        layer.drawBitmap(icon.pix,0,W,x-12,y-12,24,24,true,blit);
    }
    void card(String title){
        panel(25,10,430,198,0xff0a1128);
        panel(26,11,428,193,0xff89a3c9);
        panel(27,12,426,191,0xff233455);
        rect(29,42,422,1,0xff476089);left(title,40,27,FG);
        panel(411,17,34,20,0xff384d70);label("返回",428,27,FG);
    }
    void forecast(){
        card(PLACES[host.city]+"  天气预报");
        if(wx!=null){
            infoIcon(FORECAST_INFO_X,FORECAST_INFO_Y);
            String status=(host.offline?"离线 ":wx.stale(now)?"缓存 ":"")+wx.observed.format(HM)+" 实况";
            left(status,212,27,host.offline?HI:PALE);
        }
        panel(343,17,53,20,0xff376580);
        label(host.loading?"更新中":"刷新",369,27,AQUA);
        if(wx==null){
            label(host.loading?"正在获取天气…":"暂无天气，请联网后点击刷新",240,108,FG);
        }else{
            int a=activeDay*24+now.getHour();
            for(int i=0;i<7;i++){
                int x=60+60*i, ix=a+i;
                if(ix<wx.codeHour.length){
                    int tm=(ix%24)*60,di=ix/24;
                    label(i==0?"现在":pad(ix%24)+":00",x,55,i==0?HI:PALE);
                    tiny(x,72,i==0?wx.code:wx.codeHour[ix],tm<wx.rise[di]||tm>=wx.set[di]);
                    label(temp(i==0?wx.temp:wx.tempHour[ix]),x,90,FG);
                }
            }
            rect(38,102,403,1,0xff4a5d81);
            for(int i=0;i<7;i++){
                int d=activeDay+i,x=60+60*i;
                if(d>=7)break;
                label(i==0?"今天":i==1?"明天":dow(wx.start.plusDays(d)),x,114,i==0?HI:PALE);
                tiny(x,132,wx.dayCode[d],false);
                label(temp(wx.lo[d])+"~"+temp(wx.hi[d]),x,149,FG);
                label(percent(wx.dailyChance[d]),x,165,AQUA);
            }
        }
        rect(38,176,403,1,0xff4a5d81);
        if(wx!=null){
            left("日出 "+clock(wx.rise[activeDay])+"   日落 "+clock(wx.set[activeDay]),40,190,HI);
            left("% 降水概率",359,190,AQUA);
        }
    }
    void settings(){
        card("像素天气钟    /    设置");
        String[] items={"屏幕常亮","场景动画","显示秒数","夜间调暗"};
        String[] hints={"打开时保持亮屏","海面、云雨和星光","点时间也能切换","22:00 ~ 06:30"};
        boolean[] checked={host.awake,host.motion,host.seconds,host.nightDim};
        for(int i=0;i<4;i++){
            int x=37+(i%2)*207,y=53+i/2*51;
            panel(x,y,198,41,0xff2f4569);left(items[i],x+9,y+12,FG);
            left(hints[i],x+9,y+28,PALE);
            panel(x+155,y+12,33,17,checked[i]?0xff5ebead:0xff14253e);
            panel(x+(checked[i]?173:157),y+14,13,13,checked[i]?0xffffedbb:0xff98aac6);
        }
        panel(37,156,128,30,0xff384f76);label("城市  "+PLACES[host.city],101,171,FG);
        panel(173,156,128,30,0xff376580);label("预览天气场景",237,171,AQUA);
        panel(309,156,132,30,0xff384f76);label("查看天气预报",375,171,FG);
    }
    void cities(){
        card("选择城市");
        for(int i=0;i<PLACES.length;i++){
            int x=37+(i%6)*68,y=51+(i/6)*37;
            panel(x,y,62,31,i==host.city?0xff547a90:0xff304769);
            label(PLACES[i],x+31,y+15,i==host.city?HI:FG);
        }
    }
    boolean back(){
        if(page==0)return false;
        page=page==4?2:0;change();return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
    @Override public boolean onTouchEvent(MotionEvent ev){
        float x=ev.getX()*W/getWidth(),y=ev.getY()*H/getHeight();
        if(ev.getActionMasked()==MotionEvent.ACTION_DOWN){startX=x;startY=y;return true;}
        if(ev.getActionMasked()!=MotionEvent.ACTION_UP)return true;
        if(Math.abs(startX-x)>13||Math.abs(startY-y)>13)return true;
        performClick();hit((int)x,(int)y);invalidate();return true;
    }
    void hit(int x,int y){
        if(hasInfo()&&Math.abs(x-(page==0?HOME_INFO_X:FORECAST_INFO_X))<=14
                    &&Math.abs(y-(page==0?HOME_INFO_Y:FORECAST_INFO_Y))<=14){
            host.weatherCredits();return;
        }
        if(page==4){
            if(y>170&&x>=117&&x<=360){
                if(x>250){page=0;change();return;}
                preview=(preview+(x<185?-1:1)+sceneNames.length)%sceneNames.length;
                change();return;
            }
            return;
        }
        if(page==0){
            if(x>=429&&y<45){page=2;return;}
            if(x<100&&y<42){page=3;return;}
            if(x<275&&y>=42&&y<=125){host.seconds=!host.seconds;host.save();return;}
            if(x>=228&&y>=138&&y<=181){
                if(host.motion)scene.harbor.splash(x,y,frame);
                return;
            }
            if(y>124&&x<339){
                if(wx==null||host.offline||wx.stale(now))host.refresh();
                page=1;return;
            }
            return;
        }
        if(x<25||x>455||y<10||y>207||x>=401&&y<44){back();return;}
        if(page==1){
            if(y<44&&x>330){host.refresh();}
            return;
        }
        if(page==2){
            if(y>46&&y<151){
                int item=(x>240?1:0)+(y>=100?2:0);
                if(item==0)host.awake=!host.awake;
                if(item==1)host.motion=!host.motion;
                if(item==2)host.seconds=!host.seconds;
                if(item==3)host.nightDim=!host.nightDim;
                host.save();
            }else if(y>=151&&y<194){
                if(x<169)page=3;
                else if(x<305){preview=0;page=4;change();}
                else page=1;
            }
            return;
        }
        if(page==3&&x>=37&&x<445&&y>=51&&y<199){
            int i=(x-37)/68+6*((y-51)/37);
            if(i<PLACES.length){page=0;host.select(i);}
        }
    }
}
