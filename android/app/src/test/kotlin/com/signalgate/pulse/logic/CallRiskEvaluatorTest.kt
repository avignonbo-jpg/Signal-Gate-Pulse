package com.signalgate.pulse.logic

import com.signalgate.pulse.database.repositories.HeuristicsMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CallRiskEvaluatorTest {

    @Test
    fun failedVerification_scores75_andFlagsAtBalancedAndConservative() {
        val score = CallRiskEvaluator.calculateRiskScore(0, "FAILED")

        assertEquals(75, score)
        assertTrue(score >= HeuristicsMode.BALANCED.riskThreshold!!)
        assertTrue(score >= HeuristicsMode.CONSERVATIVE.riskThreshold!!)
    }

    @Test
    fun passedVerification_scoresZero() {
        assertEquals(0, CallRiskEvaluator.calculateRiskScore(0, "PASSED"))
    }

    @Test
    fun notVerifiedAndUnknown_score35_andDoNotFlagAtAggressive() {
        assertEquals(35, CallRiskEvaluator.calculateRiskScore(0, "NOT_VERIFIED"))
        assertEquals(35, CallRiskEvaluator.calculateRiskScore(0, "UNKNOWN"))
        assertTrue(35 < HeuristicsMode.AGGRESSIVE.riskThreshold!!)
    }

    @Test
    fun unknownLowercase_mapsToNotVerifiedWeight() {
        assertEquals(35, CallRiskEvaluator.calculateRiskScore(0, "unknown"))
    }

    @Test
    fun sourceMatches_add25EachCappedAt50_andTotalClampsAt100() {
        assertEquals(50, CallRiskEvaluator.calculateRiskScore(2, "PASSED"))
        assertEquals(50, CallRiskEvaluator.calculateRiskScore(5, "PASSED"))
        assertEquals(100, CallRiskEvaluator.calculateRiskScore(5, "FAILED"))
    }

    @Test
    fun evaluateWithAttestation_matchesCallDetailsEvaluation() {
        val evaluation = CallRiskEvaluator.evaluateWithAttestation(0, "FAILED")

        assertEquals(75, evaluation.score)
        assertEquals("FAILED", evaluation.stirLevel)
        assertEquals("HIGH", evaluation.riskLevel)
    }

    @Test
    fun nullCallDetails_returnsUnknownRiskEvaluation() {
        val evaluation = CallRiskEvaluator.evaluate(0, null)

        assertEquals("UNKNOWN", evaluation.stirLevel)
        assertEquals(35, evaluation.score)
        assertEquals("LOW", evaluation.riskLevel)
    }
}
