package com.greedyworm.snakebattle

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.greedyworm.snakebattle.ui.*

class SpinActivity : AppCompatActivity() {
    private lateinit var profile: Profile
    private lateinit var wheel: SpinWheel
    private lateinit var action: TextView
    private lateinit var status: TextView
    private lateinit var coins: TextView
    private var animator: ValueAnimator? = null
    private val ticker = object : Runnable {
        override fun run() { if (animator == null) refresh(); status.postDelayed(this, 1000) }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        profile = Profile(this)
        val k = Kit(this)
        val root = FrameLayout(this).apply { setBackgroundResource(R.drawable.carnival_backdrop) }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(k.px(20), k.px(10), k.px(20), k.px(12)) }
        val header = FrameLayout(this)
        coins = k.text("", 20f).apply { gravity=Gravity.CENTER; setBackgroundResource(R.drawable.pill_profile) }
        header.addView(coins, FrameLayout.LayoutParams(k.px(135),k.px(48),Gravity.START))
        header.addView(k.text("DAILY SPIN",26f).apply { gravity=Gravity.CENTER; setBackgroundResource(R.drawable.ribbon_pink) }, FrameLayout.LayoutParams(k.px(280),k.px(48),Gravity.CENTER))
        header.addView(k.text("✕",24f).apply { gravity=Gravity.CENTER; contentDescription="Close";setBackgroundResource(R.drawable.btn_close);setOnClickListener { finish() } },FrameLayout.LayoutParams(k.px(48),k.px(48),Gravity.END))
        col.addView(header, LinearLayout.LayoutParams(-1,k.px(52)))
        val content=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL;setBackgroundResource(R.drawable.panel_modal);setPadding(k.px(16),k.px(10),k.px(16),k.px(10)) }
        wheel=SpinWheel(this)
        content.addView(wheel,LinearLayout.LayoutParams(0,-1,1.1f))
        val right=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER;setPadding(k.px(16),k.px(12),k.px(16),k.px(12));setBackgroundResource(R.drawable.row_glass) }
        right.addView(k.text("YOUR DAILY GIFT",24f,Kit.INK,false).apply {gravity=Gravity.CENTER},LinearLayout.LayoutParams(-1,-2))
        right.addView(k.text("One free spin every day",14f,Kit.INK,false).apply {gravity=Gravity.CENTER},LinearLayout.LayoutParams(-1,-2).apply{topMargin=k.px(8)})
        right.addView(ImageView(this).apply { setImageResource(R.drawable.pic_gift);scaleType=ImageView.ScaleType.FIT_CENTER },LinearLayout.LayoutParams(-1,0,1f).apply{topMargin=k.px(10);bottomMargin=k.px(10)})
        action=k.text("FREE SPIN",22f).apply{gravity=Gravity.CENTER;setBackgroundResource(R.drawable.btn_green);setOnClickListener { spinOrClaim() }}
        right.addView(action,LinearLayout.LayoutParams(-1,k.px(58)))
        status=k.text("",14f,Kit.INK,false).apply{gravity=Gravity.CENTER;accessibilityLiveRegion=android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE}
        right.addView(status,LinearLayout.LayoutParams(-1,k.px(35)))
        content.addView(right,LinearLayout.LayoutParams(0,-1,1f).apply {marginStart=k.px(16)})
        col.addView(content,LinearLayout.LayoutParams(-1,0,1f).apply{topMargin=k.px(10)})
        root.addView(col,FrameLayout.LayoutParams(-1,-1));setContentView(root);goFullscreen(root)
        wheel.wheelAngle=SpinRules.landingAngle(profile.lastSpinIndex)
        refresh()
    }
    private fun spinOrClaim() {
        if(animator != null) return
        if(profile.spinPending) {profile.acknowledgeSpin();refresh();return}
        val index=profile.claimSpin() ?: run {refresh();return}
        action.isEnabled=false;action.text="SPINNING…";status.text="Good luck!"
        val start=wheel.wheelAngle
        val target=(start/360).toInt()*360+1800+SpinRules.landingAngle(index)
        animator=ValueAnimator.ofFloat(start,target).apply {
            duration=4200;interpolator=DecelerateInterpolator(2.5f)
            addUpdateListener {wheel.wheelAngle=it.animatedValue as Float}
            addListener(object: AnimatorListenerAdapter(){override fun onAnimationEnd(animation:Animator){animator=null;refresh()}})
            start()
        }
    }
    private fun refresh() {
        coins.text="● ${groupDigits(profile.coins)}"
        action.isEnabled=profile.canSpin || profile.spinPending
        when {
            profile.spinPending -> {action.text="✓ GREAT!";status.text="You won ${SpinRules.reward(profile.lastSpinIndex)} coins!"}
            profile.canSpin -> {action.text="↻ FREE SPIN";status.text="Ready to spin!"}
            else -> {
                action.text="COME BACK TOMORROW"
                val seconds=profile.nextSpinMillis/1000
                status.text=String.format(java.util.Locale.US,"Next spin in %02d:%02d:%02d",seconds/3600,seconds/60%60,seconds%60)
            }
        }
    }
    override fun onResume(){super.onResume();goFullscreen(window.decorView);status.post(ticker)}
    override fun onPause(){status.removeCallbacks(ticker);super.onPause()}
    override fun onDestroy(){animator?.removeAllListeners();animator?.cancel();animator=null;super.onDestroy()}
}
