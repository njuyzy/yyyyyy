package com.example.Japp.user;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.method.LinkMovementMethod;
import android.text.util.Linkify;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.example.Japp.network.ApiClient;
import com.example.Japp.network.api.UserService;
import com.example.Japp.network.models.*;
import com.example.Japp.user.util.SessionHelper;
import retrofit2.*;

public class AttractionGuideActivity extends AppCompatActivity {
    private LinearLayout root;
    private TextView status;
    private Call<Result<AttractionGuide>> pending;
    public static void open(Activity activity,String poi) {
        if(poi==null || poi.trim().isEmpty()) return;
        activity.startActivity(new Intent(activity,AttractionGuideActivity.class).putExtra("poi_id",poi));
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this); root=new LinearLayout(this); root.setOrientation(1); int pad=(int)(20*getResources().getDisplayMetrics().density); root.setPadding(pad,pad,pad,pad);
        scroll.addView(root); setContentView(scroll); com.example.Japp.util.DisplayCutoutAdapter.apply(this); load();
    }
    private void add(String title,String value) {
        if(value==null || value.trim().isEmpty()) return;
        TextView text=new TextView(this); text.setText(title.isEmpty()?value:title+"\n"+value); text.setTextSize(17); text.setPadding(0,16,0,16); root.addView(text);
        Linkify.addLinks(text,Linkify.WEB_URLS); text.setMovementMethod(LinkMovementMethod.getInstance());
    }
    private void load() {
        root.removeAllViews(); Button back=new Button(this); back.setText("返回"); back.setOnClickListener(v->finish()); root.addView(back);
        status=new TextView(this); status.setText("正在加载研学讲解…"); root.addView(status);
        String poi=getIntent().getStringExtra("poi_id");
        if(poi==null || poi.trim().isEmpty()) { status.setText("景点信息无效"); return; }
        pending=ApiClient.getClient().create(UserService.class).getAttractionGuide(poi);
        pending.enqueue(new Callback<Result<AttractionGuide>>() {
            public void onResponse(Call<Result<AttractionGuide>> c,Response<Result<AttractionGuide>> r) {
                if(isFinishing() || isDestroyed()) return;
                if(r.code()==401) { SessionHelper.handleUnauthorized(AttractionGuideActivity.this); return; }
                if(r.code()==404) { status.setText("该景点暂无已发布讲解"); return; }
                if(!r.isSuccessful() || r.body()==null || r.body().getCode()!=1 || r.body().getData()==null) { failed(); return; }
                AttractionGuide g=r.body().getData();
                status.setText("FALLBACK".equals(g.syncStatus)?"基础资料，详细讲解待补充":"PARENT".equals(g.syncStatus)?"以下为所属景点背景":"研学讲解");
                add("",g.name); add("地址",g.address); add("概览",g.summary); add("讲解",g.content);
                if(g.studyPoints!=null) for(String s:g.studyPoints) add("研学知识点",s);
                if(g.questions!=null) for(String s:g.questions) add("思考题",s);
                add("参观建议",g.visitTips); add("资料来源",g.sourceName); add("",g.sourceUrl); add("许可证",g.sourceLicense); add("来源说明",g.sourceAttribution);
            }
            public void onFailure(Call<Result<AttractionGuide>> c,Throwable t) { if(!isFinishing() && !isDestroyed() && !c.isCanceled()) failed(); }
        });
    }
    private void failed() { status.setText("讲解加载失败，请重试"); Button retry=new Button(this); retry.setText("重试"); retry.setOnClickListener(v->load()); root.addView(retry); }
    @Override protected void onDestroy() { if(pending!=null) pending.cancel(); super.onDestroy(); }
}
