package com.changhwan.campuswizard.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.changhwan.campuswizard.R;
import com.changhwan.campuswizard.model.Course;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private List<Course> courses = new ArrayList<>();
    private View timetable, btnWizard, btnWizardTop;
    private TimetableController controller;

    // 마법사에서 정한 시간표를 받아 격자에 보여줌
    private final ActivityResultLauncher<Intent> wizard = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    courses = result.getData().getSerializableExtra(WizardActivity.EXTRA_COURSES, ArrayList.class);
                    refresh();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        timetable = findViewById(R.id.timetable);
        controller = new TimetableController(timetable);
        btnWizard = findViewById(R.id.btnWizard);
        btnWizardTop = findViewById(R.id.btnWizardTop);

        View.OnClickListener open = v -> wizard.launch(new Intent(this, WizardActivity.class));
        btnWizard.setOnClickListener(open);
        btnWizardTop.setOnClickListener(open);
        refresh();
    }

    private void refresh() {
        boolean empty = courses.isEmpty();
        btnWizard.setVisibility(empty ? View.VISIBLE : View.GONE);
        btnWizardTop.setVisibility(empty ? View.GONE : View.VISIBLE);
        timetable.setVisibility(empty ? View.GONE : View.VISIBLE);
        controller.show(courses);
    }
}
