package com.local.bypass;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {

    private static final int BG_TOP = 0xFF07090B;
    private static final int BG_BOTTOM = 0xFF0A0C0F;
    private static final int CARD = 0xFF12161C;
    private static final int STROKE = 0xFF1E2530;
    private static final int TEXT = 0xFFE9EEF5;
    private static final int MUTED = 0xFF8A97A8;
    private static final int HINT = 0xFF4A5568;
    private static final int ACCENT = 0xFF5B8CFF;
    private static final int ACCENT_DEEP = 0xFF3A63C9;
    private static final int DANGER = 0xFFFF5C5C;

    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final List<View> entrance = new ArrayList<>();

    private EditText input;
    private TextView status;
    private Bar progress;
    private TextView resultUrl;
    private TextView resultMeta;
    private LinearLayout resultCard;
    private TextView bypassButton;
    private Shimmer shimmer;
    private String currentResult;
    private String lastInput;
    private boolean chained;
    private String stageLabel = "";
    private long stageStart;
    private boolean ticking;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BG_TOP);
        getWindow().setNavigationBarColor(BG_BOTTOM);
        setContentView(buildUi());
        playEntrance();
        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        if (intent == null) {
            return;
        }
        String shared = null;
        String action = intent.getAction();
        if (Intent.ACTION_SEND.equals(action)) {
            shared = intent.getStringExtra(Intent.EXTRA_TEXT);
        } else if (Intent.ACTION_VIEW.equals(action) && intent.getData() != null) {
            shared = intent.getData().toString();
        }
        if (shared == null) {
            return;
        }
        String link = firstLink(shared);
        if (link == null) {
            return;
        }
        input.setText(link);
        startBypass();
    }

    private static String firstLink(String raw) {
        String text = raw.trim();
        if (text.startsWith("http://") || text.startsWith("https://")) {
            int space = text.indexOf(' ');
            return space > 0 ? text.substring(0, space) : text;
        }
        java.util.regex.Matcher matcher =
                java.util.regex.Pattern.compile("https?://\\S+").matcher(text);
        return matcher.find() ? matcher.group() : null;
    }

    private View buildUi() {
        FrameLayout stage = new FrameLayout(this);
        GradientDrawable backdrop = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM, new int[]{BG_TOP, BG_BOTTOM});
        stage.setBackground(backdrop);

        Glow glow = new Glow(this);
        stage.addView(glow, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(430)));
        glow.setAlpha(0.42f);
        glow.animate().alpha(0.68f).setDuration(2800)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        glow.animate().alpha(0.45f).setDuration(2800).start();
                    }
                })
                .start();

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        stage.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(34), dp(22), dp(30));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.HORIZONTAL);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(hero);

        ImageView mark = new ImageView(this);
        mark.setImageResource(R.drawable.ic_logo);
        mark.setScaleType(ImageView.ScaleType.FIT_CENTER);
        mark.setElevation(dp(6));
        hero.addView(mark, new LinearLayout.LayoutParams(dp(44), dp(44)));

        TextView title = new TextView(this);
        title.setText("Bypass URL");
        title.setTextColor(TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 27);
        title.setLetterSpacing(-0.03f);
        title.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        title.setSingleLine(true);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleParams.setMargins(dp(12), 0, 0, 0);
        hero.addView(title, titleParams);
        entrance.add(hero);

        TextView subtitle = new TextView(this);
        subtitle.setText("cola o link. o destino volta limpo.");
        subtitle.setTextColor(MUTED);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        subtitle.setPadding(0, dp(12), 0, dp(22));
        root.addView(subtitle);
        entrance.add(subtitle);

        LinearLayout inputCard = new LinearLayout(this);
        inputCard.setOrientation(LinearLayout.VERTICAL);
        inputCard.setBackground(panel());
        inputCard.setElevation(dp(6));
        inputCard.setPadding(dp(18), dp(6), dp(18), dp(6));
        root.addView(inputCard, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        entrance.add(inputCard);

        input = new EditText(this);
        input.setHint("https://…");
        input.setTextColor(TEXT);
        input.setHintTextColor(HINT);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setMinLines(3);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setBackground(null);
        input.setPadding(0, dp(12), 0, dp(12));
        input.setLineSpacing(dp(3), 1f);
        inputCard.addView(input);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionsParams.setMargins(0, dp(16), 0, 0);
        root.addView(actions, actionsParams);
        entrance.add(actions);

        TextView pasteButton = makeButton("colar", false);
        pasteButton.setOnClickListener(v -> pasteFromClipboard());
        LinearLayout.LayoutParams pasteParams = new LinearLayout.LayoutParams(0, dp(52), 0.36f);
        pasteParams.setMargins(0, 0, dp(10), 0);
        actions.addView(pasteButton, pasteParams);

        bypassButton = makeButton("bypassar", true);
        bypassButton.setOnClickListener(v -> startBypass());
        actions.addView(bypassButton, new LinearLayout.LayoutParams(0, dp(52), 0.64f));

        progress = new Bar(this);
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(6));
        progressParams.setMargins(dp(4), dp(16), dp(4), 0);
        root.addView(progress, progressParams);

        status = new TextView(this);
        status.setTextColor(MUTED);
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        status.setPadding(dp(4), dp(14), dp(4), 0);
        root.addView(status);
        entrance.add(status);

        resultCard = new LinearLayout(this);
        resultCard.setOrientation(LinearLayout.VERTICAL);
        resultCard.setBackground(panel());
        resultCard.setElevation(dp(10));
        resultCard.setPadding(dp(18), dp(16), dp(18), dp(16));
        resultCard.setVisibility(View.INVISIBLE);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.setMargins(0, dp(20), 0, 0);
        root.addView(resultCard, cardParams);

        TextView resultLabel = new TextView(this);
        resultLabel.setText("destino");
        resultLabel.setTextColor(MUTED);
        resultLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        resultLabel.setAllCaps(true);
        resultLabel.setLetterSpacing(0.14f);
        resultLabel.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        resultCard.addView(resultLabel);

        resultUrl = new TextView(this);
        resultUrl.setTextColor(TEXT);
        resultUrl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        resultUrl.setTypeface(Typeface.MONOSPACE);
        resultUrl.setTextIsSelectable(true);
        resultUrl.setLineSpacing(dp(3), 1f);
        resultUrl.setPadding(0, dp(10), 0, dp(6));
        resultCard.addView(resultUrl);

        resultMeta = new TextView(this);
        resultMeta.setTextColor(MUTED);
        resultMeta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        resultMeta.setPadding(0, 0, 0, dp(14));
        resultCard.addView(resultMeta);

        LinearLayout resultActions = new LinearLayout(this);
        resultActions.setOrientation(LinearLayout.HORIZONTAL);
        resultCard.addView(resultActions);

        TextView copyButton = makeButton("copiar", true);
        copyButton.setOnClickListener(v -> copyResult());
        LinearLayout.LayoutParams copyParams = new LinearLayout.LayoutParams(0, dp(44), 1f);
        copyParams.setMargins(0, 0, dp(8), 0);
        resultActions.addView(copyButton, copyParams);

        TextView openButton = makeButton("abrir", false);
        openButton.setOnClickListener(v -> openResult());
        LinearLayout.LayoutParams openParams = new LinearLayout.LayoutParams(0, dp(44), 1f);
        openParams.setMargins(0, 0, dp(8), 0);
        resultActions.addView(openButton, openParams);

        TextView shareButton = makeButton("enviar", false);
        shareButton.setOnClickListener(v -> shareResult());
        resultActions.addView(shareButton, new LinearLayout.LayoutParams(0, dp(44), 1f));

        TextView footer = new TextView(this);
        footer.setText("gates, captcha e js pesado podem segurar o link.");
        footer.setTextColor(0xFF55617A);
        footer.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        footer.setLineSpacing(dp(3), 1f);
        footer.setPadding(dp(4), dp(24), dp(4), 0);
        root.addView(footer);

        LinearLayout credit = new LinearLayout(this);
        credit.setOrientation(LinearLayout.VERTICAL);
        credit.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams creditParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        creditParams.setMargins(0, dp(28), 0, 0);
        root.addView(credit, creditParams);
        entrance.add(credit);

        ImageView syn = new ImageView(this);
        syn.setImageResource(R.drawable.syn_mark);
        syn.setScaleType(ImageView.ScaleType.FIT_CENTER);
        syn.setAlpha(0.5f);
        credit.addView(syn, new LinearLayout.LayoutParams(dp(76), dp(27)));

        TextView byLine = new TextView(this);
        byLine.setText("equipe syn");
        byLine.setTextColor(0xFF55617A);
        byLine.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        byLine.setAllCaps(true);
        byLine.setLetterSpacing(0.2f);
        byLine.setGravity(Gravity.CENTER);
        byLine.setPadding(0, dp(7), 0, 0);
        credit.addView(byLine);

        return stage;
    }

    private void playEntrance() {
        for (int index = 0; index < entrance.size(); index++) {
            View view = entrance.get(index);
            view.setAlpha(0f);
            view.setTranslationY(dp(18));
            view.animate().alpha(1f).translationY(0f)
                    .setStartDelay(60L * index)
                    .setDuration(460)
                    .setInterpolator(new DecelerateInterpolator(1.8f))
                    .start();
        }
    }

    private TextView makeButton(String label, boolean primary) {
        TextView button = new TextView(this);
        button.setText(label);
        button.setGravity(Gravity.CENTER);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        button.setLetterSpacing(0.01f);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setTextColor(primary ? Color.WHITE : TEXT);
        button.setBackground(primary ? primaryBackground(18) : secondaryBackground(18));
        button.setElevation(dp(primary ? 6 : 1));
        button.setClickable(true);
        button.setFocusable(true);
        spring(button);
        return button;
    }

    private Drawable primaryBackground(int radiusDp) {
        GradientDrawable shape = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM, new int[]{ACCENT, ACCENT_DEEP});
        shape.setCornerRadius(dp(radiusDp));
        return withRipple(shape, radiusDp, 0x4DFFFFFF);
    }

    private Drawable secondaryBackground(int radiusDp) {
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);
        shape.setColor(CARD);
        shape.setCornerRadius(dp(radiusDp));
        shape.setStroke(dp(1), STROKE);
        return withRipple(shape, radiusDp, 0x1FFFFFFF);
    }

    private Drawable panel() {
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);
        shape.setColor(CARD);
        shape.setCornerRadius(dp(24));
        shape.setStroke(dp(1), STROKE);
        return shape;
    }

    private Drawable withRipple(Drawable content, int radiusDp, int rippleColor) {
        GradientDrawable mask = new GradientDrawable();
        mask.setCornerRadius(dp(radiusDp));
        mask.setColor(Color.WHITE);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask);
    }

    private void spring(final View view) {
        view.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View target, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        target.animate().cancel();
                        target.animate().scaleX(0.955f).scaleY(0.955f)
                                .setDuration(90)
                                .setInterpolator(new DecelerateInterpolator())
                                .start();
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        target.animate().scaleX(1f).scaleY(1f)
                                .setDuration(340)
                                .setInterpolator(new OvershootInterpolator(2.6f))
                                .start();
                        break;
                    default:
                        break;
                }
                return false;
            }
        });
    }

    private void setBusy(boolean busy) {
        if (busy) {
            bypassButton.setEnabled(false);
            shimmer = new Shimmer(dp(18), ACCENT, ACCENT_DEEP);
            bypassButton.setBackground(shimmer);
            shimmer.start();
            bypassButton.setText("bypassando");
        } else {
            if (shimmer != null) {
                shimmer.stop();
                shimmer = null;
            }
            bypassButton.setEnabled(true);
            bypassButton.setAlpha(1f);
            bypassButton.setText("bypassar");
            bypassButton.setBackground(primaryBackground(18));
            bypassButton.animate().scaleX(1f).scaleY(1f).setDuration(220).start();
        }
    }

    private static String hostOf(String url) {
        try {
            return new java.net.URL(url).getHost().toLowerCase(java.util.Locale.ROOT);
        } catch (Exception ignored) {
            return "";
        }
    }

    private void stage(int percent, String text) {
        stageLabel = text;
        stageStart = System.currentTimeMillis();
        if (percent < 100 && !ticking) {
            ticking = true;
            ui.postDelayed(ticker, 1000L);
        }
        if (percent >= 100) {
            ticking = false;
        }
        if (progress == null) {
            setStatus(text, MUTED);
            return;
        }
        progress.show();
        progress.setFillColor(ACCENT);
        progress.setValue(Math.max(0, Math.min(100, percent)), true);
        setStatus(text, MUTED);
    }

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (!ticking || progress == null || progress.getAlpha() < 0.5f) {
                ticking = false;
                return;
            }
            long seconds = (System.currentTimeMillis() - stageStart) / 1000L;
            status.setText(stageLabel + " · " + seconds + "s");
            ui.postDelayed(this, 1000L);
        }
    };

    private void fail(String text) {
        ticking = false;
        if (progress != null) {
            progress.show();
            progress.setFillColor(DANGER);
        }
        setStatus(text, DANGER);
    }

    private void clearStage() {
        ticking = false;
        if (progress != null) {
            progress.setValue(0, false);
            progress.hide();
        }
    }

    private void setStatus(String text, int color) {
        status.animate().cancel();
        status.setText(text);
        status.setTextColor(color);
        status.setAlpha(0.45f);
        status.animate().alpha(1f).setDuration(220).start();
    }

    private void revealCard() {
        resultCard.animate().cancel();
        resultCard.setVisibility(View.VISIBLE);
        resultCard.setAlpha(0f);
        resultCard.setTranslationY(dp(22));
        resultCard.setScaleX(0.96f);
        resultCard.setScaleY(0.96f);
        resultCard.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
                .setDuration(430)
                .setInterpolator(new OvershootInterpolator(1.05f))
                .start();
    }

    private void pasteFromClipboard() {
        ClipboardManager manager = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (manager == null || !manager.hasPrimaryClip() || manager.getPrimaryClip() == null) {
            toast("clipboard vazio");
            return;
        }
        ClipData clip = manager.getPrimaryClip();
        if (clip.getItemCount() == 0) {
            toast("clipboard vazio");
            return;
        }
        CharSequence text = clip.getItemAt(0).coerceToText(this);
        String link = firstLink(text.toString());
        if (link == null) {
            toast("nenhum link no clipboard");
            return;
        }
        input.setText(link);
        input.setAlpha(0.35f);
        input.animate().alpha(1f).setDuration(240).start();
        setStatus("link colado — toca em bypassar", MUTED);
    }

    private void startBypass() {
        String raw = input.getText().toString().trim();
        String link = firstLink(raw);
        if (link == null) {
            fail("cole um link http ou https");
            shake(input);
            return;
        }
        link = Resolver.unwrapCity(link);
        input.setText(link);
        lastInput = link;
        setBusy(true);
        chained = false;
        clearStage();
        stage(4, "lendo o link…");
        resultCard.animate().cancel();
        resultCard.setVisibility(View.INVISIBLE);
        currentResult = null;

        String host = "";
        try {
            host = new java.net.URL(link).getHost();
        } catch (Exception ignored) {
        }
        if (Lootlabs.isLootlabs(host)) {
            runLootlabs(link);
            return;
        }
        if (Rekonise.isRekonise(host) && Rekonise.isGate(link)) {
            runRekonise(link);
            return;
        }

        final LinkCache.Entry cached = LinkCache.get(this, link);
        if (cached != null) {
            stage(100, "do cache · " + (cached.age / 60000L) + " min atrás");
            showResult(new Resolver.Result(true, cached.url, null, cached.chain, 0L));
            return;
        }

        stage(14, "seguindo os redirects…");
        final String origin = link;
        pool.execute(() -> {
            Resolver.Result result = Resolver.resolve(origin, 20);
            if (result.ok) {
                LinkCache.put(getApplicationContext(), origin, result.url, result.chain);
            }
            ui.post(() -> showResult(result));
        });
    }

    private void runRekonise(final String link) {
        setStatus("abrindo o gate…", MUTED);
        Rekonise.run(link, new Rekonise.Listener() {
            @Override
            public void onStage(final int percent, final String message) {
                ui.post(() -> stage(percent, message));
            }

            @Override
            public void onCaptcha(final String gateUrl) {
                ui.post(() -> {
                    Intent intent = new Intent(MainActivity.this, CaptchaActivity.class);
                    intent.putExtra("url", gateUrl);
                    intent.putExtra("manual", true);
                    startActivity(intent);
                });
            }

            @Override
            public void onResult(final String url) {
                ui.post(() -> setStatus("seguindo o rastro…", MUTED));
                pool.execute(() -> {
                    Resolver.Result deep = Resolver.resolve(url, 20);
                    final String finalUrl = deep.url;
                    ui.post(() -> {
                        setBusy(false);
                        currentResult = finalUrl;
                        stage(100, "gate liberado");
                        resultUrl.setText(finalUrl);
                        resultMeta.setText(deep.ok ? "destino final · rekonise"
                                : "parou em: " + deep.error);
                        revealCard();
                    });
                });
            }

            @Override
            public void onError(final String message) {
                ui.post(() -> {
                    setBusy(false);
                    currentResult = link;
                    setStatus("gate nao liberou: " + message, DANGER);
                    resultUrl.setText(link);
                    resultMeta.setText("nao liberou · tenta de novo");
                    revealCard();
                });
            }
        });
    }

    private void runLootlabs(final String link) {
        stage(6, "abrindo o gate…");
        Lootlabs.run(link, new Lootlabs.Listener() {
            @Override
            public void onStage(final int percent, final String message) {
                ui.post(() -> stage(percent, message));
            }

            @Override
            public void onCaptcha(final String captchaUrl) {
                ui.post(() -> {
                    stage(68, "resolve a verificacao na tela");
                    Intent intent = new Intent(MainActivity.this, CaptchaActivity.class);
                    intent.putExtra("url", captchaUrl);
                    startActivity(intent);
                });
            }

            @Override
            public void onResult(final String url) {
                ui.post(() -> {
                    CaptchaActivity.closeIfOpen();
                    stage(95, "seguindo o rastro…");
                });
                pool.execute(() -> {
                    Resolver.Result deep = Resolver.resolve(url, 20);
                    final String finalUrl = deep.url;
                    ui.post(() -> {
                        setBusy(false);
                        currentResult = finalUrl;
                        stage(100, "gate liberado");
                        resultUrl.setText(finalUrl);
                        resultMeta.setText(deep.ok ? "destino final · lootlabs"
                                : "parou em: " + deep.error);
                        revealCard();
                    });
                });
            }

            @Override
            public void onError(final String message) {
                ui.post(() -> {
                    CaptchaActivity.closeIfOpen();
                    setBusy(false);
                    currentResult = link;
                    fail(message);
                    resultUrl.setText(link);
                    resultMeta.setText("nao liberou · tenta de novo");
                    revealCard();
                });
            }
        });
    }

    private void showResult(final Resolver.Result result) {
        if (!result.ok) {
            runWebGate(result);
            return;
        }
        pool.execute(() -> {
            final Resolver.Result checked = Verify.apply(result);
            ui.post(() -> finishResult(checked));
        });
    }

    private void runWebGate(final Resolver.Result first) {
        if (first.url != null && first.url.contains("alpharede")) {
            runHumanGate(first);
            return;
        }
        stage(34, "abrindo o gate com js…");
        WebGate.run(this, first.url, new WebGate.Listener() {
            @Override
            public void onStatus(final String message) {
                ui.post(() -> stage(46, message));
            }

            @Override
            public void onResult(final String next) {
                ui.post(() -> stage(72, "seguindo o rastro…"));
                pool.execute(() -> {
                    Resolver.Result deep = Resolver.resolve(next, 24);
                    final Resolver.Result winner = Verify.apply(deep.ok ? deep : first);
                    ui.post(() -> finishResult(winner));
                });
            }

            @Override
            public void onError(final String message) {
                ui.post(() -> {
                    if (message != null && message.contains("cloudflare")) {
                        setBusy(false);
                        currentResult = first.url;
                        fail("cloudflare barrou · abre no chrome");
                        resultUrl.setText(first.url);
                        resultMeta.setText("o gate fica atras da verificacao da cloudflare");
                        revealCard();
                        return;
                    }
                    finishResult(first);
                });
            }
        });
    }

    private void runHumanGate(final Resolver.Result first) {
        stage(58, "passa a verificação…");
        setBusy(true);
        CaptchaActivity.runGate(this, first.url, url -> ui.post(() -> {
            setBusy(false);
            if (url == null || url.isEmpty()) {
                currentResult = first.url;
                fail("não liberou a tempo · tenta de novo");
                resultUrl.setText(first.url);
                resultMeta.setText("o gate fica atras da verificacao");
                revealCard();
                return;
            }
            currentResult = url;
            setStatus("gate liberado", MUTED);
            resultUrl.setText(url);
            resultMeta.setText("destino final · alpharede");
            revealCard();
        }));
    }

    private void finishResult(Resolver.Result result) {
        setBusy(false);
        currentResult = result.url;

        if (!result.ok) {
            fail("não resolvi: " + result.error);
            resultUrl.setText(result.url);
            resultMeta.setText("link original · " + trace(result.chain));
            revealCard();
            return;
        }

        if (sameLink(result.url, lastInput)) {
            stage(100, "link sem gate · já é o destino");
            resultUrl.setText(result.url);
            resultMeta.setText("nenhum gate encontrado nesta url");
            revealCard();
            return;
        }

        if (!chained && (Rekonise.isRekonise(hostOf(result.url))
                || Lootlabs.isLootlabs(hostOf(result.url)))) {
            chained = true;
            setBusy(true);
            clearStage();
            stage(6, "gate encontrado no fim da cadeia · abrindo");
            lastInput = result.url;
            if (Rekonise.isRekonise(hostOf(result.url))) {
                runRekonise(result.url);
            } else {
                runLootlabs(result.url);
            }
            return;
        }

        stage(100, "pronto em " + result.millis + " ms · "
                + (result.chain.size() - 1) + " saltos");
        resultUrl.setText(result.url);
        resultMeta.setText(trace(result.chain));
        revealCard();
    }

    private static boolean sameLink(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        return trim(a).equals(trim(b));
    }

    private static String trim(String url) {
        String value = url.trim();
        int hash = value.indexOf('#');
        if (hash > 0) {
            value = value.substring(0, hash);
        }
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }

    private void shake(View view) {
        view.animate().cancel();
        view.setTranslationX(0f);
        view.animate().translationX(dp(7)).setDuration(50)
                .withEndAction(() -> view.animate().translationX(-dp(7)).setDuration(60)
                        .withEndAction(() -> view.animate().translationX(dp(4)).setDuration(55)
                                .withEndAction(() -> view.animate().translationX(0f)
                                        .setDuration(70).start())
                                .start())
                        .start())
                .start();
    }

    private String trace(List<String> chain) {
        if (chain.size() < 2) {
            return "1 passo";
        }
        StringBuilder builder = new StringBuilder();
        for (int i = 1; i < chain.size(); i++) {
            if (builder.length() > 0) {
                builder.append(" → ");
            }
            builder.append(shortHost(chain.get(i)));
        }
        return builder.toString();
    }

    private String shortHost(String url) {
        try {
            String host = new java.net.URL(url).getHost();
            return host.startsWith("www.") ? host.substring(4) : host;
        } catch (Exception exc) {
            return url;
        }
    }

    private void copyResult() {
        if (currentResult == null) {
            return;
        }
        ClipboardManager manager = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (manager == null) {
            return;
        }
        manager.setPrimaryClip(ClipData.newPlainText("link", currentResult));
        toast("copiado");
    }

    private void openResult() {
        if (currentResult == null) {
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(currentResult)));
        } catch (Exception exc) {
            toast("nenhum app pra abrir");
        }
    }

    private void shareResult() {
        if (currentResult == null) {
            return;
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, currentResult);
        startActivity(Intent.createChooser(send, "enviar link"));
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }


    private final class Bar extends View {
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF box = new RectF();
        private ValueAnimator animator;
        private float value;
        private int fillColor = ACCENT;

        Bar(Context context) {
            super(context);
            trackPaint.setColor(STROKE);
            setAlpha(0f);
        }

        void setValue(int percent, boolean smooth) {
            float target = Math.max(0f, Math.min(1f, percent / 100f));
            if (animator != null) {
                animator.cancel();
            }
            if (!smooth) {
                value = target;
                invalidate();
                return;
            }
            animator = ValueAnimator.ofFloat(value, target);
            animator.setDuration(380L);
            animator.setInterpolator(new DecelerateInterpolator(1.7f));
            animator.addUpdateListener(animation -> {
                value = (float) animation.getAnimatedValue();
                invalidate();
            });
            animator.start();
        }

        void setFillColor(int color) {
            fillColor = color;
            invalidate();
        }

        void show() {
            animate().cancel();
            animate().alpha(1f).setDuration(220L).start();
        }

        void hide() {
            animate().cancel();
            animate().alpha(0f).setDuration(180L).start();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float height = getHeight();
            float radius = height / 2f;
            box.set(0f, 0f, getWidth(), height);
            canvas.drawRoundRect(box, radius, radius, trackPaint);
            if (value <= 0f) {
                return;
            }
            float width = Math.max(height, getWidth() * value);
            box.set(0f, 0f, width, height);
            fillPaint.setShader(new LinearGradient(0f, 0f, width, 0f, fillColor,
                    fillColor == ACCENT ? ACCENT_DEEP : fillColor, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(box, radius, radius, fillPaint);
        }
    }

    private final class Glow extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Glow(Context context) {
            super(context);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float radius = Math.max(getWidth(), getHeight()) * 0.62f;
            float cx = getWidth() * 0.82f;
            float cy = -getHeight() * 0.05f;
            paint.setShader(new RadialGradient(cx, cy, radius,
                    new int[]{0x2E5B8CFF, 0x0D3A63C9, 0x00000000},
                    new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, radius, paint);
        }
    }

    private static final class Shimmer extends Drawable
            implements android.graphics.drawable.Animatable {

        private final Paint body = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sheen = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clip = new Path();
        private final RectF box = new RectF();
        private final float radius;
        private final int startColor;
        private final int endColor;
        private final ValueAnimator animator;
        private float phase;

        Shimmer(float radius, int startColor, int endColor) {
            this.radius = radius;
            this.startColor = startColor;
            this.endColor = endColor;
            animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(1150);
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    phase = (float) animation.getAnimatedValue();
                    invalidateSelf();
                }
            });
        }

        @Override
        public void draw(Canvas canvas) {
            Rect bounds = getBounds();
            box.set(bounds);
            clip.reset();
            clip.addRoundRect(box, radius, radius, Path.Direction.CW);

            body.setShader(new LinearGradient(0f, bounds.top, 0f, bounds.bottom,
                    startColor, endColor, Shader.TileMode.CLAMP));
            canvas.drawPath(clip, body);

            canvas.save();
            canvas.clipPath(clip);
            float width = bounds.width();
            float x = bounds.left - width + phase * (width * 2.2f);
            sheen.setShader(new LinearGradient(x, 0f, x + width * 0.6f, 0f,
                    new int[]{0x00FFFFFF, 0x4DFFFFFF, 0x00FFFFFF},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(box, sheen);
            canvas.restore();
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }

        @Override
        public void start() {
            if (!animator.isStarted()) {
                animator.start();
            }
        }

        @Override
        public void stop() {
            animator.cancel();
        }

        @Override
        public boolean isRunning() {
            return animator.isRunning();
        }
    }
}
