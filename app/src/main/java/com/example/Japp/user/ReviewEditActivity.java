package com.example.Japp.user;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.example.Japp.network.ApiClient;
import com.example.Japp.network.api.UserService;
import com.example.Japp.network.models.*;
import com.example.Japp.network.models.requests.ReviewRequest;
import com.example.Japp.user.util.SessionHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.List;
import retrofit2.*;

public class ReviewEditActivity extends AppCompatActivity {
    private UserService service;
    private Project project;
    private Review mine;
    private RatingBar rating;
    private EditText content;
    private Button submit, delete, retry;
    private TextView notice;
    private boolean restoringDraft;
    public static void open(Activity activity, int id) {
        activity.startActivity(new Intent(activity, ReviewEditActivity.class).putExtra("project_id", id));
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL); int pad=(int)(20*getResources().getDisplayMetrics().density); root.setPadding(pad,pad,pad,pad);
        ScrollView scroll = new ScrollView(this); scroll.addView(root); setContentView(scroll); com.example.Japp.util.DisplayCutoutAdapter.apply(this);
        Button back = new Button(this); back.setText("返回"); back.setOnClickListener(v -> finish()); root.addView(back);
        notice = new TextView(this); notice.setTextSize(20); root.addView(notice);
        rating = new RatingBar(this); rating.setNumStars(5); rating.setStepSize(1); root.addView(rating, new LinearLayout.LayoutParams(-2,-2));
        content = new EditText(this); content.setHint("分享你的带队体验"); content.setMinLines(4); root.addView(content);
        if (state != null) { restoringDraft=true; rating.setRating(state.getFloat("rating")); content.setText(state.getString("content")); }
        submit = new Button(this); submit.setText("提交评价"); root.addView(submit);
        delete = new Button(this); delete.setText("删除评价"); root.addView(delete);
        retry = new Button(this); retry.setText("重新加载"); retry.setOnClickListener(v -> load()); root.addView(retry);
        submit.setOnClickListener(v -> save());
        delete.setOnClickListener(v -> new MaterialAlertDialogBuilder(this).setTitle("删除评价？")
                .setNegativeButton("取消", null).setPositiveButton("删除", (d,w) -> mutate(service.deleteReview(mine.getId()))).show());
        service = ApiClient.getClient().create(UserService.class); load();
    }
    private void enabled(boolean value) { submit.setEnabled(value); delete.setEnabled(value && mine != null); }
    private <T> void request(Call<Result<T>> call, java.util.function.Consumer<T> success) {
        call.enqueue(new Callback<Result<T>>() {
            public void onResponse(Call<Result<T>> c, Response<Result<T>> r) {
                if (isFinishing() || isDestroyed()) return;
                if (r.code() == 401) { SessionHelper.handleUnauthorized(ReviewEditActivity.this); return; }
                if (r.isSuccessful() && r.body()!=null && r.body().getCode()==1) success.accept(r.body().getData());
                else fail(r.body()!=null ? r.body().getMsg() : "请求未成功，请重新加载确认");
            }
            public void onFailure(Call<Result<T>> c, Throwable t) { if (!isFinishing() && !isDestroyed()) fail("网络异常，请重新加载确认评价状态"); }
        });
    }
    private void fail(String text) { notice.setText(text); enabled(false); retry.setVisibility(android.view.View.VISIBLE); }
    private void load() {
        enabled(false); mine=null; notice.setText("正在查询评价…");
        request(service.getProject(getIntent().getIntExtra("project_id",0)), p -> {
            project=p;
            int me=SessionHelper.getAccountId(this);
            if (p==null || !com.example.Japp.user.util.TripActionPolicy.canReview(p, me)) {
                fail("当前行程暂不可评价"); return;
            }
            request(service.getProjectReviews(p.getId()), reviews -> {
                if (reviews==null) { fail("评价查询结果为空，请重新加载"); return; }
                for (Review review:reviews) if (review.getFromAccountId()==me && review.getToAccountId()==p.getLeaderAccountId()
                        && "USER_TO_LEADER".equals(review.getReviewType())) { mine=review; break; }
                notice.setText(p.getTitle()+"\n评价领队："+(p.getLeaderName()==null?"当前领队":p.getLeaderName()));
                if (mine!=null && !restoringDraft) { rating.setRating(mine.getOverallScore()); content.setText(mine.getContent()); }
                restoringDraft=false;
                submit.setText(mine==null?"提交评价":"保存修改");
                delete.setVisibility(mine==null?android.view.View.GONE:android.view.View.VISIBLE);
                retry.setVisibility(android.view.View.GONE); enabled(true);
            });
        });
    }
    private void save() {
        int score=(int)rating.getRating();
        if(score<1 || score>5) { Toast.makeText(this,"请选择 1～5 星评分",Toast.LENGTH_SHORT).show(); return; }
        ReviewRequest body=new ReviewRequest(project.getId(),project.getRouteId(),SessionHelper.getAccountId(this),project.getLeaderAccountId(),"USER_TO_LEADER",score,content.getText().toString().trim());
        if(mine==null) { enabled(false); request(service.createReview(body), id -> { setResult(RESULT_OK); finish(); }); }
        else mutate(service.updateReview(mine.getId(),body));
    }
    private void mutate(Call<Result> call) {
        enabled(false);
        call.enqueue(new Callback<Result>() {
            public void onResponse(Call<Result> c, Response<Result> r) {
                if(isFinishing() || isDestroyed()) return;
                if(r.code()==401) { SessionHelper.handleUnauthorized(ReviewEditActivity.this); return; }
                if(r.isSuccessful() && r.body()!=null && r.body().getCode()==1) { setResult(RESULT_OK); finish(); }
                else fail(r.body()!=null?r.body().getMsg():"操作未成功，请重新加载");
            }
            public void onFailure(Call<Result> c, Throwable t) { if(!isFinishing() && !isDestroyed()) fail("结果未确认，请重新加载"); }
        });
    }
    @Override protected void onSaveInstanceState(Bundle out) { out.putFloat("rating",rating.getRating()); out.putString("content",content.getText().toString()); super.onSaveInstanceState(out); }
}
