package cn.wenyi.iching;

import com.nlf.calendar.JieQi;
import com.nlf.calendar.Lunar;
import com.nlf.calendar.Solar;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Versioned calendrical context. Day boundary uses midnight; month/year use exact solar-term instants. */
final class CalendarContext {
    static final String VERSION="lunar-java-1.7.7+noaa-eot-1";
    final long standardTimestamp,trueSolarTimestamp;
    final String timezoneId,standardTime,trueSolarTime,timeMode;
    final double longitude,longitudeCorrectionMinutes,equationOfTimeMinutes,totalCorrectionMinutes;
    final String yearGanZhi,monthGanZhi,dayGanZhi,timeGanZhi,monthBranch,dayStem,dayBranch,xunKong;
    final String previousJie,nextJie;

    private CalendarContext(long standardTimestamp,long trueSolarTimestamp,String timezoneId,String standardTime,String trueSolarTime,String timeMode,
                            double longitude,double longitudeCorrectionMinutes,double equationOfTimeMinutes,double totalCorrectionMinutes,
                            String yearGanZhi,String monthGanZhi,String dayGanZhi,String timeGanZhi,String monthBranch,String dayStem,String dayBranch,String xunKong,
                            String previousJie,String nextJie) {
        this.standardTimestamp=standardTimestamp;this.trueSolarTimestamp=trueSolarTimestamp;this.timezoneId=timezoneId;this.standardTime=standardTime;this.trueSolarTime=trueSolarTime;this.timeMode=timeMode;
        this.longitude=longitude;this.longitudeCorrectionMinutes=longitudeCorrectionMinutes;this.equationOfTimeMinutes=equationOfTimeMinutes;this.totalCorrectionMinutes=totalCorrectionMinutes;
        this.yearGanZhi=yearGanZhi;this.monthGanZhi=monthGanZhi;this.dayGanZhi=dayGanZhi;this.timeGanZhi=timeGanZhi;this.monthBranch=monthBranch;this.dayStem=dayStem;this.dayBranch=dayBranch;this.xunKong=xunKong;
        this.previousJie=previousJie;this.nextJie=nextJie;
    }

    static CalendarContext calculate(long timestamp,double longitude,String requestedTimezone) {
        String zoneId=requestedTimezone==null||requestedTimezone.isEmpty()?TimeZone.getDefault().getID():requestedTimezone;
        TimeZone zone=TimeZone.getTimeZone(zoneId);Calendar standard=Calendar.getInstance(zone,Locale.CHINA);standard.setTimeInMillis(timestamp);
        boolean hasLongitude=Double.isFinite(longitude)&&longitude>=-180&&longitude<=180;
        double eot=equationOfTime(standard);double longitudeCorrection=0,total=0;
        if(hasLongitude){double offsetHours=zone.getOffset(timestamp)/3600000d;double centralMeridian=offsetHours*15d;longitudeCorrection=4d*(longitude-centralMeridian);total=longitudeCorrection+eot;}
        long solarTimestamp=timestamp+Math.round(total*60_000d);Calendar wall=Calendar.getInstance(zone,Locale.CHINA);wall.setTimeInMillis(solarTimestamp);
        Solar solar=Solar.fromYmdHms(wall.get(Calendar.YEAR),wall.get(Calendar.MONTH)+1,wall.get(Calendar.DAY_OF_MONTH),wall.get(Calendar.HOUR_OF_DAY),wall.get(Calendar.MINUTE),wall.get(Calendar.SECOND));
        Lunar lunar=solar.getLunar();JieQi prev=lunar.getPrevJie(true),next=lunar.getNextJie(true);
        String previous=prev==null?"":prev.getName()+" "+prev.getSolar().toYmdHms();String following=next==null?"":next.getName()+" "+next.getSolar().toYmdHms();
        return new CalendarContext(timestamp,solarTimestamp,zoneId,format(timestamp,zone),format(solarTimestamp,zone),hasLongitude?"GPS 经度真太阳时":"系统标准时间（无经度校正）",
                hasLongitude?longitude:Double.NaN,longitudeCorrection,hasLongitude?eot:0,total,
                lunar.getYearInGanZhiExact(),lunar.getMonthInGanZhiExact(),lunar.getDayInGanZhiExact2(),lunar.getTimeInGanZhi(),
                lunar.getMonthZhiExact(),lunar.getDayGanExact2(),lunar.getDayZhiExact2(),lunar.getDayXunKongExact2(),previous,following);
    }

    JSONObject toJson() {
        JSONObject o=new JSONObject();
        try{return o.put("version",VERSION).put("timezone",timezoneId).put("standard_time",standardTime).put("true_solar_time",trueSolarTime).put("time_mode",timeMode)
                .put("longitude",Double.isFinite(longitude)?longitude:JSONObject.NULL).put("longitude_correction_minutes",round(longitudeCorrectionMinutes)).put("equation_of_time_minutes",round(equationOfTimeMinutes)).put("total_correction_minutes",round(totalCorrectionMinutes))
                .put("year_ganzhi",yearGanZhi).put("month_ganzhi",monthGanZhi).put("day_ganzhi",dayGanZhi).put("time_ganzhi",timeGanZhi).put("month_branch",monthBranch).put("day_stem",dayStem).put("day_branch",dayBranch).put("xun_kong",xunKong)
                .put("previous_jie",previousJie).put("next_jie",nextJie);}catch(Exception ignored){return o;}
    }

    private static String format(long timestamp,TimeZone zone){SimpleDateFormat format=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss",Locale.CHINA);format.setTimeZone(zone);return format.format(new Date(timestamp));}
    private static double equationOfTime(Calendar calendar){int day=calendar.get(Calendar.DAY_OF_YEAR);double hour=calendar.get(Calendar.HOUR_OF_DAY)+calendar.get(Calendar.MINUTE)/60d;double gamma=2d*Math.PI/365d*(day-1+(hour-12d)/24d);return 229.18d*(0.000075d+0.001868d*Math.cos(gamma)-0.032077d*Math.sin(gamma)-0.014615d*Math.cos(2d*gamma)-0.040849d*Math.sin(2d*gamma));}
    private static double round(double value){return Math.round(value*100d)/100d;}
}
