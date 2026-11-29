package com.example.Japp.user.util;

import android.app.Activity;
import android.widget.Button;
import android.widget.Toast;
import com.example.Japp.network.api.UserService;
import com.example.Japp.network.models.Project;
import com.example.Japp.network.models.Result;
import com.example.Japp.user.ReviewEditActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import retrofit2.*;

/** Shared trip actions for both detail screens. Server remains authoritative. */
public final class TripActions {
    private TripActions() {}
    public static boolean bind(Activity activity, Button button, Project project,
                               UserService service, Runnable refresh, Runnable abandon) {
        int me = SessionHelper.getAccountId(activity);
        String status = ProjectUiHelper.normalizeStatus(project.getStatus());
        if (TripActionPolicy.canReview(project, me)) {
            button.setEnabled(true);
            button.setText("我的领队评价");
            button.setOnClickListener(v -> ReviewEditActivity.open(activity, project.getId()));
            return true;
        }
        String target = TripActionPolicy.nextStatus(project, me);
        if (target == null) return false;
        String label = "IN_PROGRESS".equals(target) ? "开始行程" : "完成行程";
        button.setEnabled(true);
        button.setText(label);
        button.setOnClickListener(v -> new MaterialAlertDialogBuilder(activity)
                .setTitle(label).setMessage("确认" + label + "？" + ("DONE".equals(target) ? "完成后成员可评价领队，群聊将按服务端规则关闭。" : ""))
                .setNeutralButton("CONFIRMED".equals(status) ? "放弃带队" : null, (dialog, which) -> abandon.run())
                .setNegativeButton("取消", null).setPositiveButton("确认", (d, w) -> {
                    button.setEnabled(false);
                    service.updateProjectStatus(project.getId(), target).enqueue(new Callback<Result>() {
                        public void onResponse(Call<Result> c, Response<Result> r) {
                            if (activity.isFinishing() || activity.isDestroyed()) return;
                            if (r.code() == 401) { SessionHelper.handleUnauthorized(activity); return; }
                            if (!r.isSuccessful() || r.body() == null || r.body().getCode() != 1)
                                Toast.makeText(activity, r.body() != null ? r.body().getMsg() : "操作未成功，请刷新后重试", Toast.LENGTH_LONG).show();
                            refresh.run();
                        }
                        public void onFailure(Call<Result> c, Throwable t) {
                            if (activity.isFinishing() || activity.isDestroyed()) return;
                            Toast.makeText(activity, "结果尚未确认，正在刷新行程", Toast.LENGTH_LONG).show();
                            refresh.run();
                        }
                    });
                }).show());
        // Preserve abandon as a separate, explicit secondary action.
        button.setOnLongClickListener(null);
        return true;
    }
}
