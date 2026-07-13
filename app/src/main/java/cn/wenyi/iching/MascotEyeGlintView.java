package cn.wenyi.iching;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

/** Eye-highlight overlay aligned to the fixed mascot PNG. */
final class MascotEyeGlintView extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);

    MascotEyeGlintView(Context context) {
        super(context);
        paint.setColor(Color.WHITE);
        paint.setStyle(Paint.Style.FILL);
        paint.setShadowLayer(3f,0f,0f,Color.argb(120,220,255,238));
        setLayerType(LAYER_TYPE_SOFTWARE,null);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float side=Math.min(getWidth(),getHeight());
        float left=(getWidth()-side)/2f,top=(getHeight()-side)/2f;
        float radius=Math.max(2f,side*0.009f);
        paint.setAlpha(235);
        canvas.drawCircle(left+side*0.289f,top+side*0.437f,radius,paint);
        canvas.drawCircle(left+side*0.477f,top+side*0.437f,radius,paint);
        paint.setAlpha(135);
        canvas.drawCircle(left+side*0.296f,top+side*0.429f,radius*0.43f,paint);
        canvas.drawCircle(left+side*0.484f,top+side*0.429f,radius*0.43f,paint);
    }
}
