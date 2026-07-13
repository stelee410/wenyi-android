package cn.wenyi.iching;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

public class HexagramView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int[] lines = {7,7,7,7,7,7};
    private boolean changed;

    public HexagramView(Context context) { super(context); init(); }
    public HexagramView(Context context, AttributeSet attrs) { super(context, attrs); init(); }
    private void init() { setMinimumHeight(dp(154)); setContentDescription("六爻卦象，从上爻至初爻显示"); }
    public void setLines(int[] lines, boolean changed) { this.lines=lines.clone(); this.changed=changed; invalidate(); }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas); paint.setStrokeCap(Paint.Cap.SQUARE); paint.setStrokeWidth(dp(8));
        float width=getWidth(), left=dp(8), right=width-dp(8), gap=dp(12), y=dp(15);
        for (int visual=5;visual>=0;visual--) {
            int value=lines[visual]; boolean yang=DivinationEngine.yang(value);
            if (changed && DivinationEngine.moving(value)) yang=!yang;
            paint.setColor(!changed && DivinationEngine.moving(value) ? Color.rgb(199,151,55) : Color.rgb(35,35,33));
            if (yang) canvas.drawLine(left,y,right,y,paint);
            else { float middle=width/2f; canvas.drawLine(left,y,middle-gap/2,y,paint); canvas.drawLine(middle+gap/2,y,right,y,paint); }
            y += dp(25);
        }
    }
    private int dp(float value) { return (int)(value*getResources().getDisplayMetrics().density+0.5f); }
}
