package com.changhwan.campuswizard.ui;

import com.changhwan.campuswizard.R;
import com.changhwan.campuswizard.model.Campus;
import com.changhwan.campuswizard.model.Combination;
import com.changhwan.campuswizard.model.Section;
import com.changhwan.campuswizard.model.TimetableMaker;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

import java.util.ArrayList;

// 3. 추천 결과 화면 (조합 하나 = ViewPager2 한 페이지, 위 탭으로 순위 이동)
public class ResultActivity extends AppCompatActivity {

    static final String[] PRIORITY_NAMES = {"동선 우선", "공강 우선", "늦게 시작"};

    Campus campus;
    ArrayList<Combination> results;
    boolean[] freeDays;
    int priority;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // 프래그먼트가 다시 만들어질 때도 결과를 쓸 수 있도록 먼저 계산
        String[] lines = getIntent().getStringArrayExtra("sections");
        freeDays = getIntent().getBooleanArrayExtra("freeDays");
        if (freeDays == null) freeDays = new boolean[5];
        priority = getIntent().getIntExtra("priority", 0);

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this, SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
        setContentView(R.layout.activity_result);
        Ui.applyInsets(findViewById(R.id.main), findViewById(R.id.layoutBottom));

        ArrayList<Section> sections = Section.fromLines(lines);
        campus = new Campus(getResources().getStringArray(R.array.buildings));
        TimetableMaker maker = new TimetableMaker(campus);
        results = maker.make(sections, freeDays, priority);

        // 고른 조건을 알약 모양으로
        LinearLayout layoutChips = findViewById(R.id.layoutChips);
        addChip(layoutChips, PRIORITY_NAMES[priority], true);
        String free = "";
        for (int i = 0; i < 5; i++) if (freeDays[i]) free += Section.DAYS.charAt(i);
        if (!free.isEmpty()) addChip(layoutChips, free + " 공강", false);

        TextView tvTitle = findViewById(R.id.tvTitle);
        ViewPager2 vpResult = findViewById(R.id.vpResult);
        TabLayout tabRank = findViewById(R.id.tabRank);
        View layoutEmpty = findViewById(R.id.layoutEmpty);

        if (results.isEmpty()) {
            tvTitle.setText("만들 수 있는 시간표가 없어요");
            vpResult.setVisibility(View.GONE);
            tabRank.setVisibility(View.GONE);
            layoutEmpty.setVisibility(View.VISIBLE);
            TextView tvEmptyReason = findViewById(R.id.tvEmptyReason);
            tvEmptyReason.setText(maker.emptyReason(sections, freeDays));
        } else {
            tvTitle.setText("시간표 " + results.size() + "개를 줄 세웠어요");
            vpResult.setAdapter(new ResultPagerAdapter(this, results.size()));
            vpResult.setUserInputEnabled(false);   // 옆으로 밀어 넘기기 끔, 순위는 탭으로만 이동
            // 탭과 ViewPager2 연결: 탭 이름 = 순위
            new TabLayoutMediator(tabRank, vpResult, new TabLayoutMediator.TabConfigurationStrategy() {
                @Override
                public void onConfigureTab(@NonNull TabLayout.Tab tab, int position) {
                    tab.setText((position + 1) + "위");
                }
            }).attach();
        }

        ImageButton btnBack = findViewById(R.id.btnBack);
        MaterialButton btnChange = findViewById(R.id.btnChange);
        MaterialButton btnEditCourses = findViewById(R.id.btnEditCourses);

        View.OnClickListener back = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        };
        btnBack.setOnClickListener(back);
        btnChange.setOnClickListener(back);

        // 첫 화면으로
        btnEditCourses.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(getApplicationContext(), MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
            }
        });
    }

    void addChip(LinearLayout parent, String text, boolean strong) {
        TextView chip = new TextView(this);
        chip.setText(text);
        chip.setTextSize(13);
        chip.setBackgroundResource(R.drawable.bg_pill);
        chip.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                getColor(strong ? R.color.primary_soft : R.color.surface)));
        chip.setTextColor(getColor(strong ? R.color.primary : R.color.ink2));
        if (strong) chip.setTypeface(null, android.graphics.Typeface.BOLD);
        int h = Ui.dp(this, 12), v = Ui.dp(this, 6);
        chip.setPadding(h, v, h, v);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMarginEnd(Ui.dp(this, 6));
        parent.addView(chip, params);
    }
}
