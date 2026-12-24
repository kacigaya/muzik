package app.muzik.data;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.res.AssetManager;
import android.os.Bundle;

import org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException;

public final class SmokeRunner extends Instrumentation {
    private boolean live;

    @Override
    public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        live = arguments != null && "true".equals(arguments.getString("live"));
        start();
    }

    @Override
    public void onStart() {
        waitForIdleSync();
        Bundle result = new Bundle();
        int code;
        try {
            if (!live) {
                AssetManager assets = getContext().getAssets();
                Smoke.replay(assets.open(Smoke.FIXTURE), assets.open(Smoke.PLAYER));
            }
            Smoke.run();
            result.putString("stream", "MUZIK_SMOKE_OK");
            code = Activity.RESULT_OK;
        } catch (Throwable failure) {
            Throwable cause = failure;
            while (cause.getCause() != null) cause = cause.getCause();
            if (live && cause instanceof SignInConfirmNotBotException) {
                result.putString("stream", "MUZIK_SMOKE_OK without audio: YouTube asked for a sign-in.");
                code = Activity.RESULT_OK;
            } else {
                StackTraceElement[] trace = cause.getStackTrace();
                String location = trace.length == 0 ? "" : " at " + trace[0];
                result.putString("stream", "Smoke test failed in " + cause.getClass().getName() + location);
                code = Activity.RESULT_CANCELED;
            }
        }
        finish(code, result);
    }
}
