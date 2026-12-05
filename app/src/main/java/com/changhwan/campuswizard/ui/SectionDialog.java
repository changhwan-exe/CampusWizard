package com.changhwan.campuswizard.ui;

import com.changhwan.campuswizard.R;
import com.changhwan.campuswizard.model.Campus;
import com.changhwan.campuswizard.model.Section;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;

// 수업 추가·수정 대화상자: 강의실 입력 미리보기, 호관 칩, 교시 보정, 입력 검사
public class SectionDialog {

    static final int[] DAY_IDS = {R.id.rbDay0, R.id.rbDay1, R.id.rbDay2, R.id.rbDay3, R.id.rbDay4};

    final Activity activity;
    final Campus campus;
    final ArrayList<Section> sections;   // MainActivity 의 목록과 같은 객체
    final Runnable onChanged;            // 목록이 바뀌면 부름 (화면 갱신)

    SectionDialog(Activity activity, Campus campus, ArrayList<Section> sections, Runnable onChanged) {
        this.activity = activity;
        this.campus = campus;
        this.sections = sections;
        this.onChanged = onChanged;
    }

    // 수업 추가(editIndex = -1) / 수정 대화상자. 수정 대화상자의 "삭제"를 누르면 onDelete 를 부름
    void show(final int editIndex, final Runnable onDelete) {
        final View dialogView = View.inflate(activity, R.layout.dialog_add_section, null);
        final AutoCompleteTextView etName = dialogView.findViewById(R.id.etName);
        final RadioGroup rgDay = dialogView.findViewById(R.id.rgDay);
        final Spinner spStart = dialogView.findViewById(R.id.spStart);
        final Spinner spEnd = dialogView.findViewById(R.id.spEnd);
        final TextView tvTimePreview = dialogView.findViewById(R.id.tvTimePreview);
        final EditText etRoom = dialogView.findViewById(R.id.etRoom);
        final View layoutRoomPreview = dialogView.findViewById(R.id.layoutRoomPreview);
        final ImageView ivRoomIcon = dialogView.findViewById(R.id.ivRoomIcon);
        final TextView tvRoomPreview = dialogView.findViewById(R.id.tvRoomPreview);
        LinearLayout layoutBuildingChips = dialogView.findViewById(R.id.layoutBuildingChips);

        // 과목명 자동완성
        ArrayList<String> names = new ArrayList<>();
        for (Section s : sections) {
            if (!names.contains(s.name)) names.add(s.name);
        }
        etName.setAdapter(new ArrayAdapter<>(activity, R.layout.item_spinner_dropdown, names));

        String[] periods = activity.getResources().getStringArray(R.array.periods);
        spStart.setAdapter(makeSpinnerAdapter(periods));
        spEnd.setAdapter(makeSpinnerAdapter(periods));

        // 수정이면 원래 값 채우기, 추가면 1~3교시 기본값
        if (editIndex >= 0) {
            Section s = sections.get(editIndex);
            etName.setText(s.name);
            rgDay.check(DAY_IDS[s.day]);
            spStart.setSelection(s.start - 1);
            spEnd.setSelection(s.end - 1);
            etRoom.setText(s.roomText());
        } else {
            spEnd.setSelection(2);
        }
        updateRoomPreview(etRoom.getText().toString(), layoutRoomPreview, ivRoomIcon, tvRoomPreview);

        // 강의실 입력 미리보기
        etRoom.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                updateRoomPreview(text.toString(), layoutRoomPreview, ivRoomIcon, tvRoomPreview);
            }
        });

        // 호관 칩: 누르면 "7-" 입력
        for (final int no : campus.numbers) {
            TextView chip = new TextView(activity);
            chip.setText(no + "호관");
            chip.setTextSize(13);
            chip.setTextColor(activity.getColor(R.color.ink2));
            chip.setBackgroundResource(R.drawable.bg_pill);
            chip.setBackgroundTintList(ColorStateList.valueOf(activity.getColor(R.color.field)));
            int h = Ui.dp(activity, 12), v = Ui.dp(activity, 7);
            chip.setPadding(h, v, h, v);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    etRoom.setText(no + "-");
                    etRoom.setSelection(etRoom.length());
                    etRoom.requestFocus();
                }
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            params.setMarginEnd(Ui.dp(activity, 6));
            layoutBuildingChips.addView(chip, params);
        }
        updateTimePreview(tvTimePreview, spStart.getSelectedItemPosition() + 1,
                spEnd.getSelectedItemPosition() + 1);

        // 시작 교시 <= 끝 교시 유지
        spStart.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (spEnd.getSelectedItemPosition() < position) spEnd.setSelection(position);
                updateTimePreview(tvTimePreview, position + 1,
                        Math.max(position, spEnd.getSelectedItemPosition()) + 1);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        spEnd.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (spStart.getSelectedItemPosition() > position) spStart.setSelection(position);
                updateTimePreview(tvTimePreview,
                        Math.min(position, spStart.getSelectedItemPosition()) + 1, position + 1);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        MaterialAlertDialogBuilder dlg = Ui.dialog(activity);
        dlg.setTitle(editIndex >= 0 ? "수업 수정" : "수업 추가");
        dlg.setView(dialogView);
        dlg.setPositiveButton(editIndex >= 0 ? "저장" : "담기", null);
        dlg.setNegativeButton("취소", null);
        if (editIndex >= 0) dlg.setNeutralButton("삭제", null);
        final AlertDialog dialog = dlg.show();

        // 입력이 틀리면 대화상자를 닫지 않음
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String name = etName.getText().toString().trim().replace(",", " ");
                if (name.isEmpty()) {
                    etName.setError("과목명을 입력해 주세요");
                    etName.requestFocus();
                    return;
                }
                int day = 0;
                for (int i = 0; i < DAY_IDS.length; i++) {
                    if (rgDay.getCheckedRadioButtonId() == DAY_IDS[i]) day = i;
                }
                int start = spStart.getSelectedItemPosition() + 1;
                int end = spEnd.getSelectedItemPosition() + 1;
                int[] room = Section.parseRoom(etRoom.getText().toString());
                if (room == null || !campus.has(room[0])) {
                    etRoom.setError(room == null ? "7-211 처럼 호관-호수로 입력해 주세요"
                            : room[0] + "호관은 캠퍼스 지도에 없어요");
                    etRoom.requestFocus();
                    return;
                }
                Section added = new Section(name, day, start, end, room[0], room[1]);

                // 같은 시간 분반 중복 방지
                for (int i = 0; i < sections.size(); i++) {
                    Section s = sections.get(i);
                    if (i != editIndex && s.name.equals(name) && s.day == day
                            && s.start == start && s.end == end) {
                        Toast.makeText(activity.getApplicationContext(), "같은 시간 분반이 이미 있어요",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                }
                if (editIndex >= 0) {
                    added.bundle = sections.get(editIndex).bundle;   // 같은 분반의 다른 수업 칸과 계속 묶이게
                    sections.set(editIndex, added);
                } else {
                    sections.add(added);
                }
                onChanged.run();
                dialog.dismiss();
            }
        });

        if (editIndex >= 0) {
            android.widget.Button btnDelete = dialog.getButton(AlertDialog.BUTTON_NEUTRAL);
            btnDelete.setTextColor(activity.getColor(R.color.warn));
            btnDelete.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                    onDelete.run();
                }
            });
        }
    }

    ArrayAdapter<String> makeSpinnerAdapter(String[] items) {
        ArrayAdapter<String> a = new ArrayAdapter<>(activity, R.layout.item_spinner, items);
        a.setDropDownViewResource(R.layout.item_spinner_dropdown);
        return a;
    }

    void updateTimePreview(TextView tv, int start, int end) {
        tv.setText(Section.periodStart(start) + " ~ " + Section.periodEnd(end)
                + "  ·  " + (end - start + 1) + "시간 수업");
    }

    // "7-" 또는 "7" 에서 호관 번호만 꺼냄
    static int buildingOf(String text) {
        return Integer.parseInt(text.trim().replace("-", ""));
    }

    // 강의실 미리보기 (틀리면 빨간색)
    void updateRoomPreview(String text, View box, ImageView icon, TextView tv) {
        int[] room = Section.parseRoom(text);
        boolean ok = false;
        if (text.trim().isEmpty()) {
            tv.setText("호관-호수로 입력하면 층은 알아서 계산해요");
            icon.setImageResource(R.drawable.ic_school);
            ok = true;
        } else if (room == null && text.trim().matches("\\d{1,3}-?") && campus.has(buildingOf(text))) {
            // 아직 입력 중 ("7-")
            int no = buildingOf(text);
            tv.setText(campus.buildingText(no) + "  ·  호수를 이어서 입력");
            icon.setImageResource(campus.elevator[no] ? R.drawable.ic_elevator : R.drawable.ic_stairs);
            ok = true;
        } else if (room == null) {
            tv.setText("7-211 처럼 호관-호수로 입력해 주세요");
            icon.setImageResource(R.drawable.ic_warning);
        } else if (!campus.has(room[0])) {
            tv.setText(room[0] + "호관은 캠퍼스 지도에 없어요");
            icon.setImageResource(R.drawable.ic_warning);
        } else {
            int floor = Section.floorOf(room[1]);
            boolean lift = campus.elevator[room[0]];
            String how;
            if (lift) how = "엘리베이터 있어요";
            else if (floor == 1) how = "1층이라 계단 없어요";
            else how = "엘리베이터 없이 계단 " + (floor - 1) + "층";
            tv.setText(room[0] + "호관 " + floor + "층  ·  " + how);
            icon.setImageResource(lift ? R.drawable.ic_elevator : R.drawable.ic_stairs);
            ok = true;
        }
        int fg = activity.getColor(ok ? R.color.primary : R.color.warn);
        tv.setTextColor(fg);
        icon.setImageTintList(ColorStateList.valueOf(fg));
        box.setBackgroundTintList(ColorStateList.valueOf(activity.getColor(ok ? R.color.primary_soft : R.color.warn_soft)));
    }
}
