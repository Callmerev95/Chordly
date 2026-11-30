package com.chordly.auth

data class AccountTransition(
    val from: String?,
    val to: String,
    val startedAt: Long,
)

enum class AccountTransitionStep {
    RELEASE_PARTY,
    PURGE_OLD_LISTENER,
    CLEAR_OLD_LISTENER_STATE,
    DETACH_WEBVIEW,
    ACTIVATE_TARGET,
}

sealed interface AccountTransitionAction {
    data object Noop : AccountTransitionAction
    data object Clear : AccountTransitionAction
    data class Rollback(val toAccountId: String?) : AccountTransitionAction
    data class Resume(val toAccountId: String) : AccountTransitionAction
}

object AccountTransitionRules {

    val releaseSteps: List<AccountTransitionStep> = listOf(
        AccountTransitionStep.RELEASE_PARTY,
        AccountTransitionStep.PURGE_OLD_LISTENER,
        AccountTransitionStep.CLEAR_OLD_LISTENER_STATE,
        AccountTransitionStep.DETACH_WEBVIEW,
    )

    fun canStart(targetAccountId: String?, profileCount: Int): Boolean =
        !targetAccountId.isNullOrBlank() && profileCount > 0

    fun shouldReleaseParty(from: String?, to: String): Boolean = from != null && from != to

    fun isComplete(transition: AccountTransition?, activeAccountId: String?): Boolean =
        transition == null || (transition.to == activeAccountId && transition.to.isNotBlank())

    fun shouldClear(transition: AccountTransition?, activeAccountId: String?): Boolean =
        transition != null && transition.to == activeAccountId

    fun isRecoverable(transition: AccountTransition?, availableAccountIds: Set<String>): Boolean =
        transition != null && transition.to in availableAccountIds

    fun rollbackTarget(transition: AccountTransition?, availableAccountIds: Set<String>): String? =
        if (transition != null && transition.to !in availableAccountIds) transition.from else null

    fun action(
        transition: AccountTransition?,
        activeAccountId: String?,
        availableAccountIds: Set<String>,
    ): AccountTransitionAction {
        if (transition == null) return AccountTransitionAction.Noop
        if (shouldClear(transition, activeAccountId)) return AccountTransitionAction.Clear
        if (isRecoverable(transition, availableAccountIds)) {
            return AccountTransitionAction.Resume(transition.to)
        }
        return AccountTransitionAction.Rollback(
            transition.from?.takeIf { it in availableAccountIds },
        )
    }
}

internal suspend fun detachOldAccount(
    from: String?,
    to: String,
    leaveParty: suspend () -> Unit,
    purgeListener: () -> Unit,
    clearState: () -> Unit,
    detachWebView: () -> Unit,
) {
    if (!AccountTransitionRules.shouldReleaseParty(from, to)) return
    leaveParty()
    purgeListener()
    clearState()
    detachWebView()
}
