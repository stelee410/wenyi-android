package cn.wenyi.iching;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.MessageDigest;

/** Collects human gesture timing and touch measurements without using a PRNG. */
final class FingerEntropyView extends View {
    interface Listener { void onProgress(int percent,int samples,boolean ready); }

    private final Paint background=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint grid=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint prompt=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final ByteArrayOutputStream samples=new ByteArrayOutputStream();
    private Listener listener;
    private int sampleCount;
    private long firstNanos,lastNanos;
    private float minX=Float.MAX_VALUE,maxX=-Float.MAX_VALUE,minY=Float.MAX_VALUE,maxY=-Float.MAX_VALUE;
    private boolean finished;

    FingerEntropyView(Context context) {
        super(context);setLayerType(LAYER_TYPE_SOFTWARE,null);
        background.setColor(Color.rgb(250,248,243));
        grid.setColor(Color.argb(34,79,141,112));grid.setStrokeWidth(dp(1));
        glow.setColor(Color.argb(44,201,154,61));glow.setStyle(Paint.Style.STROKE);glow.setStrokeWidth(dp(15));glow.setStrokeCap(Paint.Cap.ROUND);glow.setStrokeJoin(Paint.Join.ROUND);
        stroke.setColor(Color.rgb(69,130,101));stroke.setStyle(Paint.Style.STROKE);stroke.setStrokeWidth(dp(5));stroke.setStrokeCap(Paint.Cap.ROUND);stroke.setStrokeJoin(Paint.Join.ROUND);stroke.setShadowLayer(dp(4),0,dp(2),Color.argb(55,52,107,81));
        prompt.setColor(Color.rgb(137,132,124));prompt.setTextSize(dp(14));prompt.setTextAlign(Paint.Align.CENTER);
        setContentDescription("指绘随机熵采集面板");
    }

    void setListener(Listener listener){this.listener=listener;}

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);RectF panel=new RectF(dp(1),dp(1),getWidth()-dp(1),getHeight()-dp(1));
        canvas.drawRoundRect(panel,dp(20),dp(20),background);
        for(int i=1;i<6;i++){float x=getWidth()*i/6f;canvas.drawLine(x,dp(12),x,getHeight()-dp(12),grid);}
        for(int i=1;i<4;i++){float y=getHeight()*i/4f;canvas.drawLine(dp(12),y,getWidth()-dp(12),y,grid);}
        if(sampleCount==0)canvas.drawText("请用手指随意、连续地绘制轨迹",getWidth()/2f,getHeight()/2f,prompt);
        else {canvas.drawPath(path,glow);canvas.drawPath(path,stroke);}
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if(finished)return false;
        getParent().requestDisallowInterceptTouchEvent(true);
        int action=event.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){path.moveTo(event.getX(),event.getY());record(event,event.getX(),event.getY(),event.getEventTime()*1_000_000L,action,event.getPressure(),event.getSize(),event.getOrientation());}
        else if(action==MotionEvent.ACTION_MOVE){
            for(int i=0;i<event.getHistorySize();i++){float x=event.getHistoricalX(i),y=event.getHistoricalY(i);path.lineTo(x,y);record(event,x,y,event.getHistoricalEventTime(i)*1_000_000L,action,event.getHistoricalPressure(i),event.getHistoricalSize(i),event.getHistoricalAxisValue(MotionEvent.AXIS_ORIENTATION,i));}
            path.lineTo(event.getX(),event.getY());record(event,event.getX(),event.getY(),event.getEventTime()*1_000_000L,action,event.getPressure(),event.getSize(),event.getOrientation());
        } else if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){path.lineTo(event.getX(),event.getY());record(event,event.getX(),event.getY(),event.getEventTime()*1_000_000L,action,event.getPressure(),event.getSize(),event.getOrientation());getParent().requestDisallowInterceptTouchEvent(false);}
        invalidate();notifyProgress();return true;
    }

    private void record(MotionEvent event,float x,float y,long eventNanos,int action,float pressure,float size,float orientation) {
        long captureNanos=SystemClock.elapsedRealtimeNanos();if(firstNanos==0)firstNanos=captureNanos;lastNanos=captureNanos;
        minX=Math.min(minX,x);maxX=Math.max(maxX,x);minY=Math.min(minY,y);maxY=Math.max(maxY,y);sampleCount++;
        ByteBuffer data=ByteBuffer.allocate(48).order(ByteOrder.LITTLE_ENDIAN);
        data.putLong(eventNanos).putLong(captureNanos).putInt(action).putInt(event.getPointerId(event.getActionIndex()));
        data.putFloat(x).putFloat(y).putFloat(pressure).putFloat(size).putFloat(orientation).putFloat(event.getTouchMajor());
        samples.write(data.array(),0,data.position());
    }

    private void notifyProgress() {
        if(listener==null)return;long duration=getDurationMs();
        float countScore=Math.min(1f,sampleCount/100f);
        float timeScore=Math.min(1f,duration/1400f);
        float coverageX=getWidth()==0?0:(maxX-minX)/getWidth(),coverageY=getHeight()==0?0:(maxY-minY)/getHeight();
        float coverageScore=Math.min(1f,Math.min(coverageX/0.35f,coverageY/0.28f));
        int percent=Math.min(100,Math.round((countScore*0.55f+timeScore*0.20f+coverageScore*0.25f)*100));
        boolean ready=sampleCount>=64&&duration>=900&&coverageX>=0.25f&&coverageY>=0.20f;
        listener.onProgress(ready?100:Math.min(percent,99),sampleCount,ready);
    }

    int[] finish(int count) throws Exception {
        if(finished)throw new IllegalStateException("指绘熵已经提取");
        finished=true;MessageDigest digest=MessageDigest.getInstance("SHA-256");digest.update(samples.toByteArray());
        ByteBuffer meta=ByteBuffer.allocate(36).order(ByteOrder.LITTLE_ENDIAN).putInt(sampleCount).putLong(firstNanos).putLong(lastNanos).putFloat(minX).putFloat(maxX).putFloat(minY).putFloat(maxY);
        byte[] hash=digest.digest(meta.array());if(count>hash.length)throw new IllegalArgumentException("请求字节过多");
        int[] output=new int[count];for(int i=0;i<count;i++)output[i]=hash[i]&0xff;return output;
    }

    int getSampleCount(){return sampleCount;}
    long getDurationMs(){return firstNanos==0?0:(lastNanos-firstNanos)/1_000_000L;}
    private float dp(float value){return value*getResources().getDisplayMetrics().density;}
}
