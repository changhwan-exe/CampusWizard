package com.changhwan.campuswizard.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.changhwan.campuswizard.R;
import com.changhwan.campuswizard.model.Course;
import com.changhwan.campuswizard.model.Day;
import java.util.ArrayList;

// 과목 담기 -> 조건 고르기 -> 결과, 세 단계를 Fragment 로 갈아 끼움
public class WizardActivity extends AppCompatActivity {
    public static final String EXTRA_COURSES = "courses";
    private static final int[] TITLES = {R.string.step_courses, R.string.step_condition, R.string.step_result};

    private int step = 0;
    private TextView tvTitle;
    private Button btnNext;
    private WizardViewModel wizard;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wizard);
        tvTitle = findViewById(R.id.tvTitle);
        btnNext = findViewById(R.id.btnNext);
        wizard = new ViewModelProvider(this).get(WizardViewModel.class);
        if (savedInstanceState != null) step = savedInstanceState.getInt("step");

        findViewById(R.id.btnBack).setOnClickListener(v -> goBack());
        findViewById(R.id.btnPrev).setOnClickListener(v -> goBack());
        btnNext.setOnClickListener(v -> goNext());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                goBack();
            }
        });
        showStep();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("step", step);
    }

    private void showStep() {
        Fragment fragment = step == 0 ? new StepCoursesFragment()
                : step == 1 ? new StepConditionFragment() : new StepResultFragment();
        getSupportFragmentManager().beginTransaction().replace(R.id.container, fragment).commit();
        tvTitle.setText(getString(R.string.step_title, step + 1, TITLES.length, getString(TITLES[step])));
        btnNext.setText(step == TITLES.length - 1 ? R.string.finish_wizard : R.string.next);
    }

    private void goBack() {
        if (step == 0) {
            finish();
        } else {
            step--;
            showStep();
        }
    }

    private void goNext() {
        if (blocked(step == 0 && wizard.picked.isEmpty(), R.string.pick_one)
                || blocked(step == 1 && wizard.ranking.isEmpty(), R.string.pick_rank)) return;
        if (step < TITLES.length - 1) {
            step++;
            showStep();
            return;
        }
        // TODO: 실제 추천 결과로 교체. 지금은 왕복 확인용 고정 샘플
        ArrayList<Course> chosen = new ArrayList<>();
        chosen.add(new Course("모바일프로그래밍", "19-509", Day.MON, 11 * 60, 12 * 60));
        chosen.add(new Course("모바일프로그래밍", "19-509", Day.WED, 9 * 60, 11 * 60));
        chosen.add(new Course("컴퓨터구조", "7-611", Day.MON, 12 * 60, 15 * 60));
        setResult(RESULT_OK, new Intent().putExtra(EXTRA_COURSES, chosen));
        finish();
    }

    // 다음으로 못 가는 조건이면 안내 문구를 띄우고 true
    private boolean blocked(boolean missing, int messageRes) {
        if (missing) Toast.makeText(this, messageRes, Toast.LENGTH_SHORT).show();
        return missing;
    }
}
