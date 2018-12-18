package com.sankuai.keepalive.polling;

import android.app.PendingIntent;
import android.os.Bundle;

import java.io.Serializable;

/**
 * Created by shen on 17/5/10.
 */

public interface JobPendingIntentFactory extends Serializable {
    PendingIntent createPendingIntent(int jobId, Bundle extraData);
}