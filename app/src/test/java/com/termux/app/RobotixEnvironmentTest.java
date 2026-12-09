package com.termux.app;

import android.content.Context;
import android.os.Environment;

import com.termux.shared.termux.TermuxConstants;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class RobotixEnvironmentTest {
    @Test
    public void defaultsToDebianAndPersistsExplicitRecoveryChoice() {
        Context context = RuntimeEnvironment.getApplication();
        assertFalse(RobotixEnvironment.useNativeByDefault(context));
        assertFalse(RobotixEnvironment.isReady(context));
        RobotixEnvironment.useNativeByDefault(context, true);
        assertTrue(RobotixEnvironment.useNativeByDefault(context));
        RobotixEnvironment.useNativeByDefault(context, false);
        assertFalse(RobotixEnvironment.useNativeByDefault(context));
    }

    @Test
    public void loginOnlyBindsAndroidSharedStorageWhenGranted() {
        String home = TermuxConstants.TERMUX_HOME_DIR_PATH;
        List<String> privateArgs = Arrays.asList(RobotixEnvironment.loginArguments(false));
        assertEquals(Arrays.asList("login", "--isolated", "--bind", home + ":" + home,
            "--bind", home + ":/mnt/termux", RobotixEnvironment.CONTAINER), privateArgs);

        String shared = Environment.getExternalStorageDirectory().getAbsolutePath();
        List<String> sharedArgs = Arrays.asList(RobotixEnvironment.loginArguments(true));
        assertTrue(sharedArgs.contains(shared + ":" + shared));
        assertTrue(sharedArgs.contains(shared + ":/sdcard"));
        assertEquals(RobotixEnvironment.CONTAINER, sharedArgs.get(sharedArgs.size() - 1));
    }
}
