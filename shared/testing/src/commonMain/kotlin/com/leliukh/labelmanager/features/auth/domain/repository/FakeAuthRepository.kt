package com.leliukh.labelmanager.features.auth.domain.repository

import com.leliukh.labelmanager.core.network.domain.ApiResult
import com.leliukh.labelmanager.core.session.domain.models.AuthSession
import com.leliukh.labelmanager.core.session.domain.repository.testSession

/**
 * [AuthRepository] that answers with preset results and remembers what it was asked.
 *
 * @param result answer to every sign-in and sign-up
 * @param signOutResult answer to every sign-out
 */
public class FakeAuthRepository(
    public var result: ApiResult<AuthSession> = ApiResult.Success(testSession()),
    public var signOutResult: ApiResult<Unit> = ApiResult.Success(Unit),
) : AuthRepository {

    public val signIns: MutableList<Pair<String, String>> = mutableListOf()
    public val signUps: MutableList<Pair<String, String>> = mutableListOf()
    public val signOuts: MutableList<String> = mutableListOf()

    override suspend fun signIn(email: String, password: String): ApiResult<AuthSession> {
        signIns += email to password
        return result
    }

    override suspend fun signUp(email: String, password: String): ApiResult<AuthSession> {
        signUps += email to password
        return result
    }

    override suspend fun signOut(refreshToken: String): ApiResult<Unit> {
        signOuts += refreshToken
        return signOutResult
    }
}
