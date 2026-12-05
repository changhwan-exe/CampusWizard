package com.changhwan.campuswizard.ui;

import com.changhwan.campuswizard.R;
import com.changhwan.campuswizard.model.Campus;
import com.changhwan.campuswizard.model.CourseListImporter;
import com.changhwan.campuswizard.model.Importer;
import com.changhwan.campuswizard.model.Section;

import android.app.Activity;
import android.content.DialogInterface;
import android.widget.Toast;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;

// 개설강좌(res/raw/courses.txt)에서 과목 고르기와 샘플 불러오기. 학기가 바뀌면 courses.txt 만 새 표로 바꾸면 됨
public class CatalogDialog {

    final Activity activity;
    final Campus campus;
    final ArrayList<Section> sections;   // MainActivity 의 목록과 같은 객체
    final Runnable onChanged;            // 목록이 바뀌면 부름 (화면 갱신)

    CatalogDialog(Activity activity, Campus campus, ArrayList<Section> sections, Runnable onChanged) {
        this.activity = activity;
        this.campus = campus;
        this.sections = sections;
        this.onChanged = onChanged;
    }

    // 개설강좌 표 읽기. 못 읽으면 오류 대화상자를 띄우고 null
    Importer.Result read(int firstBundle) {
        try (InputStream in = activity.getResources().openRawResource(R.raw.courses)) {
            return CourseListImporter.parse(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8),
                    campus, firstBundle);
        } catch (IOException e) {
            showError("개설강좌 목록을 읽지 못했어요.");
            return null;
        }
    }

    // 과목을 골라 그 분반들을 담음
    void show() {
        final Importer.Result all = read(Section.nextBundle(sections));
        if (all == null) return;
        final String[] names = all.courses.toArray(new String[0]);
        String[] labels = new String[names.length];
        for (int i = 0; i < names.length; i++) {
            ArrayList<Integer> bundles = new ArrayList<>();
            for (Section s : all.sections) {
                if (s.name.equals(names[i]) && !bundles.contains(s.bundle)) bundles.add(s.bundle);
            }
            labels[i] = names[i] + "  (분반 " + bundles.size() + "개)";
        }
        final boolean[] checked = new boolean[names.length];
        Ui.dialog(activity)
                .setTitle("담을 과목을 골라 주세요")
                .setMultiChoiceItems(labels, checked, new DialogInterface.OnMultiChoiceClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which, boolean isChecked) {
                        checked[which] = isChecked;
                    }
                })
                .setPositiveButton("담기", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Importer.Result picked = new Importer.Result();
                        for (int i = 0; i < names.length; i++) {
                            if (!checked[i]) continue;
                            picked.courses.add(names[i]);
                            for (Section s : all.sections) if (s.name.equals(names[i])) picked.sections.add(s);
                        }
                        if (picked.courses.isEmpty()) return;
                        String error = applyResult(picked);
                        if (error != null) showError(error);
                    }
                })
                .setNegativeButton("취소", null)
                .show();
    }

    // 샘플 분반 불러오기 (이미 담은 게 있으면 먼저 물어봄)
    void loadSample() {
        if (sections.isEmpty()) {
            fillSample();
            return;
        }
        Ui.dialog(activity)
                .setTitle("샘플로 바꿀까요?")
                .setMessage("지금 담은 분반 " + Section.bundleCount(sections) + "개가 샘플 분반으로 바뀌어요.")
                .setPositiveButton("바꾸기", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        fillSample();
                    }
                })
                .setNegativeButton("취소", null)
                .show();
    }

    // 샘플 = 개설강좌의 모든 과목
    void fillSample() {
        Importer.Result all = read(0);
        if (all == null) return;
        sections.clear();
        sections.addAll(all.sections);
        onChanged.run();
        Toast.makeText(activity.getApplicationContext(), "샘플 분반 " + Section.bundleCount(sections) + "개를 담았어요",
                Toast.LENGTH_SHORT).show();
    }

    // 불러온 수업을 합침. 담을 게 없으면 오류 문장 반환
    String applyResult(Importer.Result result) {
        if (result.sections.isEmpty()) {
            if (result.skipped.isEmpty()) return "시간표에서 수업을 찾지 못했어요";
            return "담을 수 있는 수업이 없어요\n" + joinLines(result.skipped, 3);
        }
        int before = sections.size();
        int duplicates = Importer.merge(sections, result.sections);
        int added = sections.size() - before;
        onChanged.run();

        String message = added > 0
                ? "과목 " + result.courses.size() + "개에서 수업 " + added + "칸을 담았어요."
                : "불러온 분반 " + duplicates + "개가 모두 이미 담겨 있어요.";
        if (added > 0 && duplicates > 0) message += "\n이미 담은 분반 " + duplicates + "개는 건너뛰었어요.";
        if (!result.skipped.isEmpty()) {
            message += "\n\n담지 못한 수업 " + result.skipped.size() + "칸\n" + joinLines(result.skipped, 5);
        }
        Ui.dialog(activity)
                .setTitle(added > 0 ? "시간표를 불러왔어요" : "새로 담을 분반이 없어요")
                .setMessage(message)
                .setPositiveButton("확인", null)
                .show();
        return null;
    }

    void showError(String message) {
        Ui.dialog(activity)
                .setTitle("불러오지 못했어요")
                .setMessage(message)
                .setPositiveButton("확인", null)
                .show();
    }

    // 목록을 "· 항목" 줄로, 너무 많으면 "외 n칸"
    static String joinLines(ArrayList<String> items, int max) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size() && i < max; i++) {
            if (i > 0) sb.append('\n');
            sb.append("· ").append(items.get(i));
        }
        if (items.size() > max) sb.append("\n외 ").append(items.size() - max).append("칸");
        return sb.toString();
    }
}
