package com.changhwan.campuswizard.ui;

import com.changhwan.campuswizard.R;

import android.content.Context;
import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

// 여러 화면에서 쓰는 도우미
public class Ui {

    // 모든 대화상자를 같은 흰색 둥근 모양으로
    static MaterialAlertDialogBuilder dialog(Context context) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context);
        builder.setBackground(context.getDrawable(R.drawable.bg_dialog));
        return builder;
    }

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
