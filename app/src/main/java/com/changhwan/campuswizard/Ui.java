package com.changhwan.campuswizard;

import android.content.Context;
import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

// 여러 화면에서 같이 쓰는 작은 도우미
public class Ui {

    static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    // 상태바 높이만큼 화면 위를, 내비게이션바 높이만큼 아래 버튼 영역을 띄움
    static void applyInsets(View root, final View bottomBar) {
        final int basePadding = bottomBar.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, 0);
            bottomBar.setPadding(bottomBar.getPaddingLeft(), bottomBar.getPaddingTop(),
                    bottomBar.getPaddingRight(), basePadding + bars.bottom);
            return insets;
        });
    }
}
