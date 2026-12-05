package com.changhwan.campuswizard.ui;

import com.changhwan.campuswizard.R;
import com.changhwan.campuswizard.model.Campus;
import com.changhwan.campuswizard.model.Section;
import com.changhwan.campuswizard.model.TimetableMaker;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;

// 2. 조건 고르기 화면
public class ConditionActivity extends AppCompatActivity {

    String[] lines;
    ArrayList<Section> sections;
    TimetableMaker maker;
    CheckBox[] cbDays;
    RadioGroup rgPriority;
    TextView tvLive, tvFreeDesc;
    MaterialButton btnMake;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this, SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
        setContentView(R.layout.activity_condition);
        Ui.applyInsets(findViewById(R.id.main), findViewById(R.id.layoutBottom));

        // 과목 입력 화면에서 넘어온 분반 목록
        lines = getIntent().getStringArrayExtra("sections");
        sections = Section.fromLines(lines);
        maker = new TimetableMaker(new Campus(getResources().getStringArray(R.array.buildings)));

        TextView tvInfo = findViewById(R.id.tvInfo);
        tvInfo.setText("과목 " + Section.groupCount(sections) + "개 · 분반 "
                + Section.bundleCount(sections) + "개를 담았어요");

        cbDays = new CheckBox[]{
                findViewById(R.id.cbMon), findViewById(R.id.cbTue), findViewById(R.id.cbWed),
                findViewById(R.id.cbThu), findViewById(R.id.cbFri)
        };
        rgPriority = findViewById(R.id.rgPriority);
        tvLive = findViewById(R.id.tvLive);
        tvFreeDesc = findViewById(R.id.tvFreeDesc);
        btnMake = findViewById(R.id.btnMake);
        ImageButton btnBack = findViewById(R.id.btnBack);

        // 요일을 누를 때마다 만들 수 있는 조합 수를 바로 다시 계산
        CompoundButton.OnCheckedChangeListener dayListener = new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                updateLive();
            }
        };
        for (CheckBox cb : cbDays) cb.setOnCheckedChangeListener(dayListener);

        btnMake.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean[] freeDays = freeDays();
                int count = 0;
                for (boolean f : freeDays) if (f) count++;
                if (count == 5) {   // 다 공강이면 시간표를 못 만듦
                    Toast.makeText(getApplicationContext(),
                            "모든 요일을 공강으로 할 수는 없어요", Toast.LENGTH_SHORT).show();
                    return;
                }

                int priority = 0;                               // 동선 우선
                int id = rgPriority.getCheckedRadioButtonId();
                if (id == R.id.rbFree) priority = 1;            // 공강 우선
                else if (id == R.id.rbLate) priority = 2;       // 늦게 시작

                Intent intent = new Intent(getApplicationContext(), ResultActivity.class);
                intent.putExtra("sections", lines);
                intent.putExtra("freeDays", freeDays);
                intent.putExtra("priority", priority);
                startActivity(intent);
            }
        });

        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        updateLive();
    }

    boolean[] freeDays() {
        boolean[] freeDays = new boolean[5];
        for (int i = 0; i < 5; i++) freeDays[i] = cbDays[i].isChecked();
        return freeDays;
    }

    // 아래 안내 문구 · 버튼을 지금 조건에 맞게 바꿈
    void updateLive() {
        boolean[] free = freeDays();
        String freeText = "";
        for (int i = 0; i < 5; i++) if (free[i]) freeText += Section.DAYS.charAt(i);
        if (freeText.isEmpty()) tvFreeDesc.setText("고른 요일에는 수업을 넣지 않아요");
        else if (freeText.length() == 5) tvFreeDesc.setText("모든 요일을 쉴 수는 없어요");
        else tvFreeDesc.setText(freeText + "요일은 수업 없이 비워 둘게요");

        int count = maker.make(sections, free, 0).size();
        if (count > 0) {
            tvLive.setText("지금 조건이면 시간표 " + count + "개를 만들 수 있어요");
            tvLive.setTextColor(getColor(R.color.good));
            tvLive.setBackgroundTintList(ColorStateList.valueOf(getColor(R.color.good_soft)));
            btnMake.setEnabled(true);
            btnMake.setText("시간표 " + count + "개 비교하기");
        } else {
            // 0개인 이유 안내
            tvLive.setText("이 조건으로는 시간표를 만들 수 없어요\n" + maker.emptyReason(sections, free));
            tvLive.setTextColor(getColor(R.color.warn));
            tvLive.setBackgroundTintList(ColorStateList.valueOf(getColor(R.color.warn_soft)));
            btnMake.setEnabled(false);
            btnMake.setText("공강 요일을 줄여 주세요");
        }
    }
}
