package com.sankuai.meituan.keepalive.polling;

import android.content.Intent;
import android.os.Bundle;

import java.io.Serializable;

/**
 * Created by shen on 17/5/10.
 */

public interface JobPollingIntentFactory extends Serializable {
    Intent createPendingIntent(int jobId, Bundle extraData);
}