package com.changhwan.campuswizard.ui;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.changhwan.campuswizard.R;
import com.changhwan.campuswizard.model.Campus;
import com.changhwan.campuswizard.model.Course;
import com.changhwan.campuswizard.model.Day;
import com.changhwan.campuswizard.model.TimetableStore;
import java.util.ArrayList;
import java.util.List;

// 메인: 정한 시간표(오늘 카드, 시간표, 이동 경로 지도). 없으면 마법사로 안내
public class MainActivity extends AppCompatActivity {
    private List<Course> courses;
    private View content, emptyBox, btnWizardTop;
    private TextView tvToday;
    private TimetableController controller;
    private RouteSection route;

    // 마법사에서 정한 시간표를 받아 저장하고 보여줌
    @SuppressWarnings("unchecked")
    private final ActivityResultLauncher<Intent> wizard = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    courses = result.getData().getSerializableExtra(WizardActivity.EXTRA_COURSES, ArrayList.class);
                    TimetableStore.save(this, courses);
                    refresh();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        courses = TimetableStore.load(this);   // 저번에 정한 시간표
        content = findViewById(R.id.content);
        emptyBox = findViewById(R.id.emptyBox);
        btnWizardTop = findViewById(R.id.btnWizardTop);
        tvToday = findViewById(R.id.tvToday);
        controller = new TimetableController(findViewById(R.id.timetable));
        route = new RouteSection(findViewById(R.id.routeBox), Campus.load(this));
        View.OnClickListener open = v -> wizard.launch(new Intent(this, WizardActivity.class));
        findViewById(R.id.btnWizard).setOnClickListener(open);
        btnWizardTop.setOnClickListener(open);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();   // 날짜가 바뀐 뒤 돌아와도 오늘 표시가 맞도록
    }

    private void refresh() {
        boolean empty = courses.isEmpty();
        emptyBox.setVisibility(empty ? View.VISIBLE : View.GONE);
        btnWizardTop.setVisibility(empty ? View.GONE : View.VISIBLE);
        content.setVisibility(empty ? View.GONE : View.VISIBLE);
        if (empty) return;

        Day today = Day.today();
        List<Course> todayClasses = today == null ? new ArrayList<>() : RouteSection.classesOn(courses, today);
        StringBuilder sb = new StringBuilder();
        if (todayClasses.isEmpty()) {
            sb.append(getString(R.string.today_none));
        } else {
            sb.append(getString(R.string.today_title, today.label));
            for (Course c : todayClasses) {
                sb.append('\n').append(getString(R.string.today_line, Course.clock(c.startMin), Course.clock(c.endMin), c.name, c.room));
            }
        }
        int firstLine = todayClasses.isEmpty() ? sb.length() : getString(R.string.today_title, today.label).length();
        SpannableString text = new SpannableString(sb);
        text.setSpan(new StyleSpan(Typeface.BOLD), 0, firstLine, 0);   // 첫 줄만 굵게
        tvToday.setText(text);
        controller.show(courses);
        controller.highlight(today);
        route.show(courses, today);
    }
}
