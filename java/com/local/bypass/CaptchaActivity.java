package com.local.bypass;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class CaptchaActivity extends Activity {

    private static final int BG = 0xFF17110C;
    private static final int CARD = 0xFF221812;
    private static final int STROKE = 0xFF3A2A1C;
    private static final int TEXT = 0xFFF7EFE6;
    private static final int MUTED = 0xFFA08A76;

    private static final String UA = "Mozilla/5.0 (Linux; Android 14; Pixel 7) "
            + "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36";

    private static CaptchaActivity current;

    interface OnLink {
        void onLink(String url);
    }

    private static OnLink pendingLink;
    private boolean gate;
    private int gateTicks;

    static void runGate(Activity from, String url, OnLink callback) {
        pendingLink = callback;
        android.content.Intent intent = new android.content.Intent(from, CaptchaActivity.class);
        intent.putExtra("url", url);
        intent.putExtra("gate", true);
        from.startActivity(intent);
    }

    private WebView web;

    static void closeIfOpen() {
        CaptchaActivity activity = current;
        if (activity != null && !activity.isFinishing()) {
            activity.finish();
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        current = this;
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        gate = getIntent().getBooleanExtra("gate", false);
        String url = getIntent().getStringExtra("url");
        if (url == null) {
            finish();
            return;
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(16), dp(12), dp(8), dp(12));
        root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView title = new TextView(this);
        title.setText(gate ? "passa a verificação" : "confirme que é humano");
        title.setTextColor(TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        header.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView close = new TextView(this);
        close.setText("fechar");
        close.setGravity(Gravity.CENTER);
        close.setPadding(dp(14), 0, dp(14), 0);
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        close.setTextColor(TEXT);
        GradientDrawable background = new GradientDrawable();
        background.setColor(CARD);
        background.setCornerRadius(dp(12));
        background.setStroke(dp(1), STROKE);
        close.setBackground(background);
        close.setClickable(true);
        close.setOnClickListener(v -> finish());
        header.addView(close, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));

        TextView hint = new TextView(this);
        hint.setText(gate
                ? "resolve o desafio e espera — o link sai sozinho"
                : "marca a caixa e volta — o link aparece sozinho");
        hint.setTextColor(MUTED);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        hint.setPadding(dp(16), 0, dp(16), dp(10));
        root.addView(hint);

        web = new WebView(this);
        root.addView(web, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportMultipleWindows(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setUserAgentString(UA);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);

        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                startPolling();
            }
        });
        web.setBackgroundColor(Color.TRANSPARENT);
        web.loadUrl(url);

        setContentView(root);
    }

    private void startPolling() {
        if (web == null) {
            return;
        }
        web.postDelayed(() -> {
            if (web == null) {
                return;
            }
            if (gate) {
                gateTicks++;
                String here = web.getUrl();
                if (here != null && !here.contains("alpharede") && here.startsWith("http")
                        && !here.contains("challenges.cloudflare.com")) {
                    deliver(here);
                    return;
                }
                web.evaluateJavascript(GATE_JS, value -> {
                    String link = unquote(value);
                    if (link != null && link.startsWith("http")) {
                        deliver(link);
                        return;
                    }
                    if (gateTicks > 90) {
                        deliver(null);
                        return;
                    }
                    startPolling();
                });
                return;
            }
            web.evaluateJavascript(TOKEN_JS, value -> {
                String token = unquote(value);
                if (token != null && token.length() > 10) {
                    Lootlabs.submitCaptchaToken(token);
                    android.widget.Toast.makeText(this, "captcha resolvido",
                            android.widget.Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                startPolling();
            });
        }, 1200);
    }

    private void deliver(String url) {
        OnLink callback = pendingLink;
        pendingLink = null;
        if (callback != null) {
            callback.onLink(url);
        }
        if (url == null) {
            android.widget.Toast.makeText(this, "nao liberou a tempo",
                    android.widget.Toast.LENGTH_SHORT).show();
        }
        finish();
    }

    private String unquote(String raw) {
        if (raw == null) {
            return null;
        }
        String value = raw.trim();
        if (value.startsWith("\"") && value.endsWith("\"") && value.length() > 1) {
            value = value.substring(1, value.length() - 1);
        }
        value = value.replace("\\\"", "\"").replace("\\\\", "\\");
        if (value.equals("null") || value.isEmpty()) {
            return null;
        }
        return value;
    }

    @Override
    protected void onDestroy() {
        if (current == this) {
            current = null;
        }
        if (web != null) {
            web.stopLoading();
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }

    private static final String TOKEN_JS =
            "(function(){var t='';try{if(window.TOKEN){t=String(window.TOKEN);}"
            + "if(!t){var el=document.querySelector('input[name=\"cf-turnstile-response\"]');"
            + "if(el&&el.value){t=el.value;}}"
            + "if(!t){var el2=document.querySelector('[name=\"cf-turnstile-response\"]');"
            + "if(el2&&el2.value){t=el2.value;}}}catch(e){}return t;})()";

    private static final String GATE_JS = String.join("\n",
            "(function(){",
            "  try{",
            "    if(window.__bpyAr&&!window.__bpyAr.url&&window.__bpyAr.at&&(Date.now()-window.__bpyAr.at>9000)){window.__bpyAr=null;window.__bpyArBusy=0;}",
            "    if(window.__bpyAr&&window.__bpyAr.url)return window.__bpyAr.url;",
            "    if(!window.__bpyAr&&!window.__bpyArBusy){",
            "      window.__bpyArBusy=1;window.__bpyAr={phase:'boot',at:Date.now()};",
            "      (function(){",
            "        var origin=location.origin,slug=location.pathname.replace(/\\/+$/,'');",
            "        function enc(o){return encodeURIComponent(JSON.stringify(o));}",
            "        function j(u,opt){",
            "          return fetch(u,opt||{}).then(function(r){",
            "            return r.text().then(function(t){var v=null;try{v=JSON.parse(t);}catch(e){}return {code:r.status,body:v};});",
            "          }).catch(function(){return {code:0,body:null};});",
            "        }",
            "        function done(p,c,u){window.__bpyAr={phase:p,code:c,url:u||'',at:Date.now()};}",
            "        function walk(s,c){",
            "          var p=Promise.resolve(null);",
            "          for(var i=1;i<=s.totalStage+1;i++){(function(i){p=p.then(function(prev){",
            "            if(prev)return prev;",
            "            return j(origin+'/api/trpc/linkSession.nextStage?input='+enc({json:{token:s.sessionToken,progress:i,stageId:s.stageId}})).then(function(r){",
            "              var d=r.body&&r.body.result&&r.body.result.data&&r.body.result.data.json&&r.body.result.data.json.destinationLink;",
            "              return (d&&d.indexOf('exemplo.com')<0)?d:null;",
            "            });",
            "          });})(i);}",
            "          return p.then(function(u){done('walk',c,u);});",
            "        }",
            "        function run(id){",
            "          return fetch(origin+'/api/trpc/linkSession.create',{method:'POST',credentials:'include',headers:{'content-type':'application/json'},body:JSON.stringify({json:{linkId:id}})})",
            "          .then(function(r){return r.json().catch(function(){return null;});})",
            "          .then(function(c){",
            "            var t=c&&c.result&&c.result.data&&c.result.data.json&&c.result.data.json.urlToken;",
            "            if(!t)return null;",
            "            return fetch(origin+slug+'?t='+encodeURIComponent(t)+'&i=1',{credentials:'include'})",
            "            .then(function(){return j(origin+'/api/session-info');})",
            "            .then(function(r){",
            "              var s=r.body;",
            "              if(!s||!s.hasSession||!s.sessionToken||!s.totalStage)return null;",
            "              return walk(s,r.code);",
            "            });",
            "          }).catch(function(){return null;});",
            "        }",
            "        j(origin+'/api/session-info').then(function(r){",
            "          var s=r.body;",
            "          if(s&&s.hasSession&&s.sessionToken&&s.totalStage){return walk(s,r.code);}",
            "          window.__bpyAr={phase:'nologin',code:r.code,at:Date.now()};",
            "          var chain=Promise.resolve(null);",
            "          for(var k=1;k<=6;k++){(function(k){chain=chain.then(function(prev){return prev?prev:run(k);});})(k);}",
            "          return chain.then(function(u){if(!window.__bpyAr.url)done('create',r.code,u);});",
            "        });",
            "      })();",
            "    }",
            "  }catch(e){}",
            "  return (window.__bpyAr&&window.__bpyAr.url)?window.__bpyAr.url:'';",
            "})()");

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
