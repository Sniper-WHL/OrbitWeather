package dev.orbitweather.coast;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.IOException;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.json.JSONObject;
import org.json.JSONArray;

final class Weather {
    static final ZoneId ZONE=ZoneId.of("Asia/Shanghai");
    static final DateTimeFormatter HM=DateTimeFormatter.ofPattern("HH:mm",Locale.US);
    static final String[] PLACES={
        "珠海","香洲","金湾","斗门","横琴","澳门","香港","深圳","广州","中山","佛山","东莞",
        "江门","惠州","肇庆","汕头","厦门","海口","北京","上海","杭州","武汉","成都","重庆"};
    static final String[] COORDS={
        "22.27,113.57","22.27,113.54","22.15,113.36","22.21,113.30","22.12,113.55","22.20,113.55",
        "22.32,114.17","22.54,114.06","23.13,113.26","22.52,113.39","23.02,113.12","23.02,113.75",
        "22.58,113.08","23.11,114.42","23.05,112.47","23.35,116.68","24.48,118.09","20.04,110.33",
        "39.90,116.40","31.23,121.47","30.27,120.16","30.59,114.30","30.57,104.07","29.56,106.55"};
    static final String[] DIR={"北","东北","东","东南","南","西南","西","西北"};
    static final int[] BEAUFORT={1,6,12,20,29,39,50,62,75,89,103,118,134,150,167,184,202};
    final int temp,feel,humidity,code,level,city,drift;
    final String wind;
    final LocalDateTime observed;
    final long saved;
    final int[] hi,lo,dayCode,tempHour,codeHour,chance,dailyChance,rise,set;
    final LocalDate start;
    Weather(int c,String raw,long savedAt) throws Exception{
        saved=savedAt;city=c;
        JSONObject root=new JSONObject(raw),now=root.getJSONObject("current"),daily=root.getJSONObject("daily"),hourly=root.getJSONObject("hourly");
        observed=LocalDateTime.parse(now.getString("time"));
        temp=(int)Math.round(now.getDouble("temperature_2m"));
        feel=(int)Math.round(now.getDouble("apparent_temperature"));
        humidity=now.getInt("relative_humidity_2m");
        code=now.getInt("weather_code");
        double speed=now.getDouble("wind_speed_10m");
        int k=0;while(k<BEAUFORT.length && speed>=BEAUFORT[k])k++;
        level=k;
        int heading=(int)((now.getDouble("wind_direction_10m")+22.5)/45)%8;
        wind=level==0?"静风":DIR[heading]+"风";
        drift=heading>=5?1:-1;
        start=LocalDate.parse(daily.getJSONArray("time").getString(0));
        hi=ints(daily,"temperature_2m_max");lo=ints(daily,"temperature_2m_min");
        dayCode=ints(daily,"weather_code");dailyChance=ints(daily,"precipitation_probability_max");
        rise=times(daily,"sunrise");set=times(daily,"sunset");
        codeHour=ints(hourly,"weather_code");chance=ints(hourly,"precipitation_probability");tempHour=ints(hourly,"temperature_2m");
        if(hi.length<7||lo.length<7||dayCode.length<7||dailyChance.length<7||rise.length<7||set.length<7||
            codeHour.length<168||chance.length<168||tempHour.length<168)throw new IOException("Incomplete forecast");
    }
    static int[] times(JSONObject j,String field)throws Exception{
        JSONArray a=j.getJSONArray(field);int[] out=new int[a.length()];
        for(int i=0;i<out.length;i++)out[i]=LocalDateTime.parse(a.getString(i)).toLocalTime().toSecondOfDay()/60;
        return out;
    }
    static int[] ints(JSONObject j,String field)throws Exception{
        JSONArray a=j.getJSONArray(field);int[] out=new int[a.length()];
        for(int i=0;i<out.length;i++)out[i]=a.isNull(i)?-999:(int)Math.round(a.getDouble(i));
        return out;
    }
    static String get(int index)throws Exception{
        String[] coord=COORDS[index].split(",");
        String u="https://api.open-meteo.com/v1/forecast?latitude="+coord[0]+"&longitude="+coord[1]+
            "&timezone=Asia%2FShanghai&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m,wind_direction_10m"+
            "&hourly=temperature_2m,weather_code,precipitation_probability&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,precipitation_probability_max&forecast_days=7";
        HttpsURLConnection con=(HttpsURLConnection)new URL(u).openConnection();
        con.setRequestProperty("Accept","application/json");
        con.setRequestProperty("User-Agent","OrbitWeather/1.2.1 (Android; https://github.com/Sniper-WHL/OrbitWeather)");
        con.setConnectTimeout(10000);con.setReadTimeout(13000);
        try{
            if(con.getResponseCode()!=200)throw new IOException("Weather service HTTP "+con.getResponseCode());
            try(InputStream in=con.getInputStream(); ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buf=new byte[4096];int count;
                while((count=in.read(buf))!=-1){
                    out.write(buf,0,count);
                    if(out.size()>260000)throw new IOException("Unexpected data");
                }
                return out.toString("UTF-8");
            }
        }finally{con.disconnect();}
    }
    int day(LocalDateTime t){return (int)(t.toLocalDate().toEpochDay()-start.toEpochDay());}
    boolean usable(LocalDateTime t){return day(t)>=0 && day(t)<7;}
    boolean stale(LocalDateTime t){long minutes=Duration.between(observed,t).toMinutes();return minutes>50||minutes< -20;}
    static int kind(int code){
        if(code==0 || code==1)return Coast.CLEAR;
        if(code==2)return Coast.CLOUDS;
        if(code==3)return Coast.GREY;
        if(code==45||code==48)return Coast.FOG;
        if((code>=71&&code<=77)||code==85||code==86)return Coast.SNOW;
        if(code>=95)return Coast.STORM;
        return code<0?Coast.GREY:Coast.RAIN;
    }
    static String desc(int code){
        switch(code){
            case 0:return "晴";case 1:return "晴间多云";case 2:return "多云";case 3:return "阴";
            case 45:case 48:return "雾";
            case 51:case 53:case 55:return "毛毛雨";
            case 56:case 57:case 66:case 67:return "冻雨";
            case 61:return "小雨";case 63:return "中雨";case 65:return "大雨";
            case 71:return "小雪";case 73:return "中雪";case 75:return "大雪";case 77:return "米雪";
            case 80:case 81:return "阵雨";case 82:return "强阵雨";case 85:case 86:return "阵雪";
            case 95:return "雷雨";case 96:case 99:return "雷阵雨";
            default:return "--";
        }
    }
    static String clock(int min){return pad(min/60)+":"+pad(min%60);}
    static String pad(int n){return (n<10?"0":"")+n;}
    static String dow(LocalDate d){return "星期"+"一二三四五六日".charAt(d.getDayOfWeek().getValue()-1);}
    static String temp(int i){return i==-999?"--":i+"°";}
    static String percent(int i){return i<0?"--":i+"%";}
}
