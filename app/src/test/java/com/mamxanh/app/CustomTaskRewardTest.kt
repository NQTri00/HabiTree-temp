package com.mamxanh.app

import com.mamxanh.app.feature.tasks.domain.usecase.normalizeCustomTaskReward
import com.mamxanh.shared.model.Balance
import com.mamxanh.shared.model.TaskConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CustomTaskRewardTest {
    @Test
    fun normalizeCustomTaskRewardClampsTo0Through50AndStripsLeadingZeros() {
        assertEquals(0, normalizeCustomTaskReward("0"))
        assertEquals(0, normalizeCustomTaskReward("000"))
        assertEquals(3, normalizeCustomTaskReward("03"))
        assertEquals(3, normalizeCustomTaskReward("003"))
        assertEquals(25, normalizeCustomTaskReward("25"))
        assertEquals(50, normalizeCustomTaskReward("50"))
        assertEquals(50, normalizeCustomTaskReward("51"))
        assertEquals(50, normalizeCustomTaskReward("9999"))
        assertNull(normalizeCustomTaskReward(""))
        assertNull(normalizeCustomTaskReward("   "))
    }

    @Test
    fun taskConfigRewardUsesCustomRewardClampedAndDailyTargetIsFive() {
        assertEquals(5, Balance.DAILY_CLEAR_TARGET)
        assertEquals(0, TaskConfig(title = "Test", customReward = 0).reward)
        assertEquals(3, TaskConfig(title = "Test", customReward = 3).reward)
        assertEquals(50, TaskConfig(title = "Test", customReward = 75).reward)
    }
}
