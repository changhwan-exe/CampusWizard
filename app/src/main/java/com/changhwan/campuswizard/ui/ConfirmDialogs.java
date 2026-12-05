package com.changhwan.campuswizard.ui;

import com.changhwan.campuswizard.model.Section;

import android.app.Activity;
import android.content.DialogInterface;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;

// 분반 삭제와 모두 지우기 확인 대화상자
public class ConfirmDialogs {

    final Activity activity;
    final ArrayList<Section> sections;   // MainActivity 의 목록과 같은 객체
    final Runnable onChanged;            // 목록이 바뀌면 부름 (화면 갱신)

    ConfirmDialogs(Activity activity, ArrayList<Section> sections, Runnable onChanged) {
        this.activity = activity;
        this.sections = sections;
        this.onChanged = onChanged;
    }

    void clear() {
        if (sections.isEmpty()) return;
        Ui.dialog(activity)
                .setTitle("모두 지울까요?")
                .setMessage("담은 분반 " + Section.bundleCount(sections) + "개가 모두 지워져요.")
                .setPositiveButton("모두 지우기", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        sections.clear();
                        onChanged.run();
                    }
                })
                .setNegativeButton("취소", null)
                .show();
    }

    // 분반 삭제 (칸이 여러 개면 전체 / 이 칸만)
    void delete(final int position) {
        final Section s = sections.get(position);
        StringBuilder slots = new StringBuilder();
        int count = 0;
        for (Section t : sections) {
            if (t.sameBundle(s)) {
                slots.append("\n· ").append(t.timeText()).append(" · ").append(t.roomText()).append("호");
                count++;
            }
        }
        MaterialAlertDialogBuilder builder = Ui.dialog(activity)
                .setTitle("분반 삭제")
                .setNegativeButton("취소", null);
        if (count == 1) {
            builder.setMessage(s.name + " " + String.format("%02d", s.no) + "분반을 지울까요?" + slots)
                    .setPositiveButton("삭제", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            sections.remove(position);
                            onChanged.run();
                        }
                    });
        } else {
            builder.setMessage(s.name + " " + String.format("%02d", s.no) + "분반은 수업이 " + count
                            + "칸이에요." + slots + "\n\n한 칸만 지우면 나머지 칸만 남은 분반이 돼요.")
                    .setPositiveButton("분반 전체 삭제", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            for (int i = sections.size() - 1; i >= 0; i--) {   // 뒤에서부터 지워야 위치가 안 밀림
                                if (sections.get(i).sameBundle(s)) sections.remove(i);
                            }
                            onChanged.run();
                        }
                    })
                    .setNeutralButton("이 칸만", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            sections.remove(position);
                            onChanged.run();
                        }
                    });
        }
        builder.show();
    }
}
