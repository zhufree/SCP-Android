package info.free.scp.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JobNameTest {
    @Test
    fun oldAndMisspelledSavedJobsMapToSameRanks() {
        for (level in 0..5) {
            assertEquals(PreferenceUtil.jobNameForLevel("安全人员", level), PreferenceUtil.jobNameForLevel("安保人员", level))
            assertEquals(
                PreferenceUtil.jobNameForLevel("机动特遣队作业员", level),
                PreferenceUtil.jobNameForLevel("机动特遣队成员", level)
            )
        }
        assertEquals("实习守卫", PreferenceUtil.jobNameForLevel("安保人员", 0))
        assertEquals("保安官", PreferenceUtil.jobNameForLevel("安全人员", 5))
        assertEquals("实习机动特遣队作业员", PreferenceUtil.jobNameForLevel("机动特遣队成员", 0))
        assertEquals("机动特遣队主管", PreferenceUtil.jobNameForLevel("机动特遣队作业员", 5))
    }

    @Test
    fun blankUnknownAndOutOfRangeDoNotCrashOrMatch() {
        for (job in listOf("", " ", "未知职业", "安全", "机动特遣队", "研究员 ")) {
            for (level in -1..6) assertEquals("$job/$level", "", PreferenceUtil.jobNameForLevel(job, level))
        }
        assertEquals("", PreferenceUtil.jobNameForLevel("研究员", 6))
        assertEquals("", PreferenceUtil.jobNameForLevel("研究员", -1))
    }

    @Test
    fun everyJobOfferedInSettingsHasRanks() {
        assertEquals(
            listOf("收容专家", "研究员", "安全人员", "战术反应人员", "外勤特工", "机动特遣队作业员"),
            PreferenceUtil.jobChoices
        )
        assertTrue("安保人员" !in PreferenceUtil.jobChoices && "机动特遣队成员" !in PreferenceUtil.jobChoices)
        for (job in PreferenceUtil.jobChoices) {
            for (level in 0..5) assertTrue("$job/$level", PreferenceUtil.jobNameForLevel(job, level).isNotBlank())
        }
    }
}
