package com.example.data.repository

import android.content.Context
import com.example.data.local.DevicePreferences
import com.example.data.model.AdminUsersPage
import com.example.data.model.AdminUsersStats
import com.example.data.model.BillAllocation
import com.example.data.model.CurrencyOption
import com.example.data.model.Expense
import com.example.data.model.Group
import com.example.data.model.GroupMember
import com.example.data.model.MemberRemainderStat
import com.example.data.model.SettlementRequest
import com.example.data.model.SplitCalculator
import com.example.data.model.UserProfile
import com.example.data.remote.FirebaseConfig
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.unwrapFirestoreException
import com.example.ui.i18n.AppErrorCodes
import com.example.ui.i18n.AppLanguage
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class ShareBillRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val prefs: DevicePreferences
) : AppBillRepository {
    constructor(context: Context) : this(
        db = FirebaseConfig.firestore(context.applicationContext),
        auth = FirebaseAuth.getInstance(),
        prefs = DevicePreferences(context.applicationContext)
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException(AppErrorCodes.NOT_SIGNED_IN)

    private fun defaultShortIdForUid(uid: String): String {
        val clean = uid.filter { it.isLetterOrDigit() }.uppercase()
        val suffix = if (clean.length >= 6) {
            clean.takeLast(6)
        } else {
            abs(uid.hashCode()).toString().padStart(6, '0').take(6)
        }
        return "IGO-$suffix"
    }

    private fun randomGroupCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) {
                append(chars[Random.nextInt(chars.length)])
            }
        }
    }

    override fun observeAppLanguage(): Flow<AppLanguage> = prefs.languageFlow

    override suspend fun setAppLanguage(language: AppLanguage) {
        prefs.setAppLanguage(language)
    }

    fun observeOfflineTrialActive(): Flow<Boolean> = prefs.offlineTrialFlow

    suspend fun setOfflineTrialActive(active: Boolean) {
        prefs.setOfflineTrialActive(active)
    }

    fun observeAuthUser(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        trySend(auth.currentUser)
        auth.addAuthStateListener(listener)
        awaitClose {
            auth.removeAuthStateListener(listener)
        }
    }

    fun currentAuthUser(): FirebaseUser? = auth.currentUser

    override fun isCurrentUserVerifiedAdmin(): Boolean = FirebaseConfig.isVerifiedAdmin(auth.currentUser)

    override fun observeUserProfile(userId: String): Flow<UserProfile> = callbackFlow {
        if (userId.isBlank()) {
            trySend(UserProfile())
            close()
            return@callbackFlow
        }
        val path = "users/$userId"
        val listener = db.collection("users").document(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, path)
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    trySend(snapshot.toUserProfile())
                } else {
                    trySend(
                        UserProfile(
                            userId = userId,
                            displayName = "",
                            shortId = defaultShortIdForUid(userId),
                            avatarData = null
                        )
                    )
                }
            }
        awaitClose { listener.remove() }
    }

    override suspend fun touchUserActivity(userId: String) {
        if (userId.isBlank() || auth.currentUser?.uid != userId) return
        val path = "users/$userId"
        try {
            val docRef = db.collection("users").document(userId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
        }
    }

    private val adminPageCursors = ConcurrentHashMap<String, DocumentSnapshot>()

    override suspend fun fetchAdminUsersStats(): Result<AdminUsersStats> {
        if (!isCurrentUserVerifiedAdmin()) {
            return Result.success(AdminUsersStats())
        }
        val path = "users"
        return try {
            val totalSnap = db.collection("users")
                .count()
                .get(AggregateSource.SERVER)
                .await()
            val dayAgo = Timestamp(Date(System.currentTimeMillis() - 86_400_000L))
            val activeSnap = db.collection("users")
                .whereGreaterThanOrEqualTo("lastActiveAt", dayAgo)
                .count()
                .get(AggregateSource.SERVER)
                .await()
            Result.success(
                AdminUsersStats(
                    totalUsers = totalSnap.count,
                    activeLast24h = activeSnap.count
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    override suspend fun fetchAdminUsersPage(
        pageSize: Int,
        cursorToken: String?
    ): Result<AdminUsersPage> {
        if (!isCurrentUserVerifiedAdmin()) {
            return Result.success(AdminUsersPage())
        }
        val path = "users"
        val safePageSize = pageSize.coerceIn(1, 50)
        return try {
            if (cursorToken == null) {
                adminPageCursors.clear()
            }
            var query: Query = db.collection("users")
                .orderBy("lastActiveAt", Query.Direction.DESCENDING)
                .limit((safePageSize + 1).toLong())
            val cursorSnap = cursorToken?.let { adminPageCursors[it] }
            if (cursorToken != null && cursorSnap != null) {
                query = query.startAfter(cursorSnap)
            }
            val snapshot = query.get().await()
            val docs = snapshot.documents
            val hasMore = docs.size > safePageSize
            val pageDocs = if (hasMore) docs.take(safePageSize) else docs
            val nextToken = if (hasMore && pageDocs.isNotEmpty()) {
                val lastDoc = pageDocs.last()
                val token = "cur_${lastDoc.id}_${System.nanoTime()}"
                adminPageCursors[token] = lastDoc
                token
            } else {
                null
            }
            Result.success(
                AdminUsersPage(
                    users = pageDocs.map { it.toUserProfile() },
                    hasMore = hasMore,
                    nextCursorToken = nextToken
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    override suspend fun searchAdminUsers(query: String, limit: Int): Result<List<UserProfile>> {
        if (!isCurrentUserVerifiedAdmin()) {
            return Result.success(emptyList())
        }
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            return fetchAdminUsersPage(pageSize = limit, cursorToken = null).map { it.users }
        }
        val path = "users"
        val safeLimit = limit.coerceIn(1, 50).toLong()
        return try {
            val collected = linkedMapOf<String, UserProfile>()
            val upper = trimmed.uppercase(Locale.US)
            if (upper.startsWith("IGO")) {
                val idSnap = db.collection("users")
                    .whereGreaterThanOrEqualTo("shortId", upper)
                    .whereLessThanOrEqualTo("shortId", "$upper\uf8ff")
                    .limit(safeLimit)
                    .get()
                    .await()
                idSnap.documents.forEach { doc ->
                    val user = doc.toUserProfile()
                    collected[user.userId] = user
                }
            }

            val nameCandidates = listOf(
                trimmed,
                trimmed.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
                }
            ).distinct()

            for (prefix in nameCandidates) {
                val nameSnap = db.collection("users")
                    .orderBy("displayName")
                    .startAt(prefix)
                    .endAt("$prefix\uf8ff")
                    .limit(safeLimit)
                    .get()
                    .await()
                nameSnap.documents.forEach { doc ->
                    val user = doc.toUserProfile()
                    collected.putIfAbsent(user.userId, user)
                }
            }

            val results = collected.values
                .sortedByDescending { it.lastActiveAt }
                .take(safeLimit.toInt())
            Result.success(results)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    override suspend fun saveUserProfile(
        displayName: String,
        avatarData: String?,
        updateAvatar: Boolean
    ): Result<UserProfile> {
        val trimmedName = displayName.trim()
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid"
        return try {
            require(trimmedName.length in 1..50) { AppErrorCodes.EMPTY_NAME }
            val userRef = db.collection("users").document(uid)
            val existing = userRef.get().await()
            val cleanAvatar = avatarData?.takeIf { it.isNotBlank() }

            val shortId = if (existing.exists()) {
                existing.getString("shortId")?.takeIf { it.isNotBlank() } ?: defaultShortIdForUid(uid)
            } else {
                defaultShortIdForUid(uid)
            }

            val finalAvatar: String?
            if (!existing.exists()) {
                finalAvatar = cleanAvatar
                val createMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to trimmedName,
                    "shortId" to shortId,
                    "avatarData" to cleanAvatar,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastActiveAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.set(createMap).await()
            } else {
                finalAvatar = if (updateAvatar) cleanAvatar else existing.getString("avatarData")
                val updateMap = mutableMapOf<String, Any>(
                    "displayName" to trimmedName,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastActiveAt" to FieldValue.serverTimestamp()
                )
                if (updateAvatar) {
                    updateMap["avatarData"] = cleanAvatar ?: FieldValue.delete()
                }
                userRef.update(updateMap).await()
            }

            // Propagate updated displayName / avatar into all groups the user belongs to
            val memberGroups = db.collection("groups")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            if (!memberGroups.isEmpty) {
                memberGroups.documents.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { groupDoc ->
                        val memberRef = groupDoc.reference.collection("members").document(uid)
                        val memberUpdate = mutableMapOf<String, Any>(
                            "displayName" to trimmedName,
                            "activeNow" to true,
                            "lastActiveAt" to FieldValue.serverTimestamp()
                        )
                        if (updateAvatar) {
                            memberUpdate["avatarData"] = cleanAvatar ?: FieldValue.delete()
                        }
                        batch.update(memberRef, memberUpdate)
                    }
                    try {
                        batch.commit().await()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        handleFirestoreError(e, OperationType.UPDATE, "groups/*/members/$uid")
                    }
                }
            }

            val now = System.currentTimeMillis()
            Result.success(
                UserProfile(
                    userId = uid,
                    displayName = trimmedName,
                    shortId = shortId,
                    avatarData = finalAvatar,
                    createdAt = existing.getTimestampMillis("createdAt", now),
                    lastActiveAt = now
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override fun observeUserGroups(userId: String): Flow<List<Group>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "groups"
        val listener = db.collection("groups")
            .whereArrayContains("memberUids", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    close(error)
                    return@addSnapshotListener
                }
                val groups = snapshot?.documents
                    ?.map { it.toGroup(password = null) }
                    ?.sortedByDescending { it.updatedAt }
                    .orEmpty()
                trySend(groups)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun generateUniqueGroupCode(): Result<String> {
        return try {
            requireUserId()
            repeat(15) {
                val candidate = randomGroupCode()
                val snap = db.collection("groups").document(candidate).get().await()
                if (!snap.exists()) {
                    return Result.success(candidate)
                }
            }
            Result.failure(IllegalStateException(AppErrorCodes.GENERATE_CODE_FAILED))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "groups")
            Result.failure(e)
        }
    }

    override suspend fun createGroup(
        name: String,
        groupCode: String,
        password: String?,
        currency: CurrencyOption,
        avatarData: String?,
        profile: UserProfile
    ): Result<String> {
        val trimmedName = name.trim()
        val cleanCode = groupCode.trim().uppercase()
        val cleanPassword = password?.trim()?.takeIf { it.isNotEmpty() }
        val cleanAvatar = avatarData?.takeIf { it.isNotBlank() }
        val path = "groups/$cleanCode"
        return try {
            val uid = requireUserId()
            require(trimmedName.length in 1..60) { AppErrorCodes.EMPTY_GROUP_NAME }
            require(cleanCode.matches(Regex("^[A-Z0-9]{6}$"))) { AppErrorCodes.INVALID_GROUP_CODE }

            val groupRef = db.collection("groups").document(cleanCode)
            if (groupRef.get().await().exists()) {
                return Result.failure(IllegalStateException(AppErrorCodes.CODE_ALREADY_USED))
            }

            val batch = db.batch()
            val groupMap = mutableMapOf<String, Any?>(
                "groupCode" to cleanCode,
                "name" to trimmedName,
                "currency" to currency.code,
                "hasPassword" to (cleanPassword != null),
                "avatarData" to cleanAvatar,
                "ownerId" to uid,
                "memberUids" to listOf(uid),
                "memberCount" to 1L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            batch.set(groupRef, groupMap)

            if (cleanPassword != null) {
                val secretRef = groupRef.collection("private").document("secret")
                batch.set(
                    secretRef,
                    mapOf(
                        "ownerId" to uid,
                        "passcode" to cleanPassword,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val memberRef = groupRef.collection("members").document(uid)
            val memberMap = mutableMapOf<String, Any?>(
                "userId" to uid,
                "displayName" to profile.displayName.ifBlank { "You" },
                "shortId" to profile.shortId.ifBlank { defaultShortIdForUid(uid) },
                "avatarData" to profile.avatarData?.takeIf { it.isNotBlank() },
                "role" to "OWNER",
                "activeNow" to true,
                "lastActiveAt" to FieldValue.serverTimestamp(),
                "joinedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            batch.set(memberRef, memberMap)

            batch.commit().await()
            Result.success(cleanCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun lookupGroupByCode(groupCode: String): Result<Group?> {
        val cleanCode = groupCode.trim().uppercase()
        val path = "groups/$cleanCode"
        return try {
            requireUserId()
            require(cleanCode.matches(Regex("^[A-Z0-9]{6}$"))) { AppErrorCodes.INVALID_GROUP_CODE }
            val snap = db.collection("groups").document(cleanCode).get().await()
            val group = if (snap.exists()) snap.toGroup(password = null) else null
            Result.success(group)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    override suspend fun joinGroup(
        groupCode: String,
        password: String?,
        profile: UserProfile
    ): Result<Unit> {
        val cleanCode = groupCode.trim().uppercase()
        val path = "groups/$cleanCode"
        var groupHasPassword = false
        return try {
            val uid = requireUserId()
            require(cleanCode.matches(Regex("^[A-Z0-9]{6}$"))) { AppErrorCodes.INVALID_GROUP_CODE }

            val groupRef = db.collection("groups").document(cleanCode)
            val cleanPwd = password?.trim()

            db.runTransaction { tx ->
                val groupSnap = tx.get(groupRef)
                if (!groupSnap.exists()) {
                    throw IllegalStateException(AppErrorCodes.withArg(AppErrorCodes.GROUP_NOT_FOUND, cleanCode))
                }
                val hasPassword = groupSnap.getBoolean("hasPassword") ?: false
                groupHasPassword = hasPassword
                val ownerId = groupSnap.getString("ownerId").orEmpty()
                val existingUids = (groupSnap.get("memberUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()

                if (uid in existingUids) {
                    return@runTransaction null
                }

                if (hasPassword) {
                    if (cleanPwd.isNullOrEmpty()) {
                        throw IllegalArgumentException(AppErrorCodes.EMPTY_PASSWORD)
                    }
                    val proofRef = groupRef.collection("joinProofs").document(uid)
                    tx.set(
                        proofRef,
                        mapOf(
                            "userId" to uid,
                            "passcode" to cleanPwd,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val updatedUids = existingUids + uid
                tx.update(
                    groupRef,
                    mapOf(
                        "memberUids" to updatedUids,
                        "memberCount" to updatedUids.size.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val memberRef = groupRef.collection("members").document(uid)
                val memberMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to profile.displayName.ifBlank { "You" },
                    "shortId" to profile.shortId.ifBlank { defaultShortIdForUid(uid) },
                    "avatarData" to profile.avatarData?.takeIf { it.isNotBlank() },
                    "role" to if (ownerId == uid) "OWNER" else "MEMBER",
                    "activeNow" to true,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "joinedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                tx.set(memberRef, memberMap)
                null
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            val fsErr = e.unwrapFirestoreException()
            if (groupHasPassword && fsErr?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                Result.failure(IllegalArgumentException(AppErrorCodes.WRONG_PASSWORD))
            } else {
                Result.failure(e)
            }
        }
    }

    private fun observeGroupDoc(groupCode: String): Flow<Group?> = callbackFlow {
        if (groupCode.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val path = "groups/$groupCode"
        val listener = db.collection("groups").document(groupCode)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, path)
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    trySend(snapshot.toGroup(password = null))
                } else {
                    trySend(null)
                }
            }
        awaitClose { listener.remove() }
    }

    private fun observeGroupPasscodeIfMember(groupCode: String): Flow<String?> = callbackFlow {
        val path = "groups/$groupCode/private/secret"
        val listener = db.collection("groups").document(groupCode)
            .collection("private").document("secret")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, path)
                    trySend(null)
                    return@addSnapshotListener
                }
                trySend(snapshot?.getString("passcode"))
            }
        awaitClose { listener.remove() }
    }

    override fun observeGroup(groupCode: String): Flow<Group?> =
        observeGroupDoc(groupCode).flatMapLatest { group ->
            val currentUid = auth.currentUser?.uid
            if (group != null && group.hasPassword && currentUid != null && currentUid in group.memberUids) {
                observeGroupPasscodeIfMember(groupCode).map { passcode ->
                    group.copy(password = passcode)
                }
            } else {
                flowOf(group)
            }
        }

    override fun observeGroupMembers(groupCode: String, currentUserId: String): Flow<List<GroupMember>> = callbackFlow {
        if (groupCode.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "groups/$groupCode/members"
        val listener = db.collection("groups").document(groupCode)
            .collection("members")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents
                    ?.map { it.toGroupMember() }
                    ?.sortedWith(
                        compareByDescending<GroupMember> { it.userId == currentUserId }
                            .thenBy { it.joinedAt }
                    )
                    .orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    override fun observeGroupExpenses(groupCode: String): Flow<List<Expense>> = callbackFlow {
        if (groupCode.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "groups/$groupCode/expenses"
        val listener = db.collection("groups").document(groupCode)
            .collection("expenses")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents
                    ?.map { it.toExpense(groupCode) }
                    ?.sortedByDescending { it.createdAt }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    override fun observeGroupSettlements(groupCode: String): Flow<List<SettlementRequest>> = callbackFlow {
        if (groupCode.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "groups/$groupCode/settlements"
        val listener = db.collection("groups").document(groupCode)
            .collection("settlements")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents
                    ?.map { it.toSettlementRequest(groupCode) }
                    ?.sortedByDescending { it.createdAt }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun addFriendMember(groupCode: String, friendName: String): Result<Unit> {
        // Cloud groups authenticate members individually via Google Sign-In & Group ID.
        return Result.failure(IllegalStateException(AppErrorCodes.ADD_MEMBER_FAILED))
    }

    override suspend fun removeMember(groupCode: String, userId: String): Result<Unit> {
        val path = "groups/$groupCode"
        return try {
            val currentUid = requireUserId()
            val groupRef = db.collection("groups").document(groupCode)

            db.runTransaction { tx ->
                val groupSnap = tx.get(groupRef)
                if (!groupSnap.exists()) {
                    throw IllegalStateException(AppErrorCodes.GROUP_DELETED_OR_NOT_FOUND)
                }
                val ownerId = groupSnap.getString("ownerId").orEmpty()
                if (currentUid != ownerId || userId == ownerId) {
                    throw IllegalStateException(AppErrorCodes.ACTION_FAILED)
                }
                val existingUids = (groupSnap.get("memberUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
                val updatedUids = existingUids.filter { it != userId }
                tx.update(
                    groupRef,
                    mapOf(
                        "memberUids" to updatedUids,
                        "memberCount" to updatedUids.size.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.delete(groupRef.collection("members").document(userId))
                null
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateGroupDetails(
        groupCode: String,
        name: String,
        currency: CurrencyOption,
        avatarData: String?
    ): Result<Unit> {
        val trimmedName = name.trim()
        val path = "groups/$groupCode"
        return try {
            requireUserId()
            require(trimmedName.length in 1..60) { AppErrorCodes.EMPTY_GROUP_NAME }
            val cleanAvatar = avatarData?.takeIf { it.isNotBlank() }
            val updateMap = mapOf<String, Any>(
                "name" to trimmedName,
                "currency" to currency.code,
                "avatarData" to (cleanAvatar ?: FieldValue.delete()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("groups").document(groupCode).update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun leaveGroup(groupCode: String, userId: String): Result<Unit> {
        val path = "groups/$groupCode"
        return try {
            val uid = requireUserId()
            require(uid == userId) { AppErrorCodes.LEAVE_GROUP_FAILED }
            val groupRef = db.collection("groups").document(groupCode)

            db.runTransaction { tx ->
                val groupSnap = tx.get(groupRef)
                if (!groupSnap.exists()) {
                    throw IllegalStateException(AppErrorCodes.GROUP_DELETED_OR_NOT_FOUND)
                }
                val ownerId = groupSnap.getString("ownerId").orEmpty()
                if (uid == ownerId) {
                    throw IllegalStateException(AppErrorCodes.LEAVE_GROUP_FAILED)
                }
                val existingUids = (groupSnap.get("memberUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
                val updatedUids = existingUids.filter { it != uid }
                tx.update(
                    groupRef,
                    mapOf(
                        "memberUids" to updatedUids,
                        "memberCount" to updatedUids.size.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.delete(groupRef.collection("members").document(uid))
                null
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteGroup(groupCode: String): Result<Unit> {
        val path = "groups/$groupCode"
        return try {
            requireUserId()
            val groupRef = db.collection("groups").document(groupCode)

            val subCollections = listOf(
                "settlements",
                "calculationHistory",
                "remainderStats",
                "expenses",
                "joinProofs",
                "private",
                "members"
            )

            val toDelete = mutableListOf<DocumentReference>()
            for (sub in subCollections) {
                val snap = groupRef.collection(sub).get().await()
                snap.documents.forEach { toDelete.add(it.reference) }
            }

            toDelete.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { ref -> batch.delete(ref) }
                batch.commit().await()
            }

            groupRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun addExpense(
        groupCode: String,
        description: String,
        amount: Double,
        payer: GroupMember,
        participantUids: List<String>,
        receiptData: String?,
        createdByUid: String
    ): Result<Unit> {
        val trimmedDesc = description.trim()
        val distinctParticipants = participantUids.distinct().filter { it.isNotBlank() }
        val path = "groups/$groupCode/expenses"
        return try {
            val uid = requireUserId()
            require(trimmedDesc.length in 1..120) { AppErrorCodes.EMPTY_EXPENSE_DESC }
            require(amount > 0.0 && amount <= 1_000_000_000_000.0) { AppErrorCodes.INVALID_AMOUNT }
            require(distinctParticipants.isNotEmpty()) { AppErrorCodes.EMPTY_PARTICIPANTS }

            val groupRef = db.collection("groups").document(groupCode)
            val expensesCol = groupRef.collection("expenses")
            val statsCol = groupRef.collection("remainderStats")
            val historyCol = groupRef.collection("calculationHistory")

            val expenseId = "exp_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val historyId = "hist_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val cleanReceipt = receiptData?.takeIf { it.isNotBlank() }
            val nowMillis = System.currentTimeMillis()

            db.runTransaction { tx ->
                val groupSnap = tx.get(groupRef)
                if (!groupSnap.exists()) {
                    throw IllegalStateException(AppErrorCodes.GROUP_DELETED_OR_NOT_FOUND)
                }
                val currency = CurrencyOption.fromCode(groupSnap.getString("currency"))

                val existingStatsMap = mutableMapOf<String, MemberRemainderStat>()
                distinctParticipants.forEachIndexed { idx, pUid ->
                    val statSnap = tx.get(statsCol.document(pUid))
                    if (statSnap.exists()) {
                        existingStatsMap[pUid] = MemberRemainderStat(
                            userId = pUid,
                            opportunityCount = (statSnap.get("opportunityCount") as? Number)?.toLong() ?: 0L,
                            receivedUnits = (statSnap.get("receivedUnits") as? Number)?.toLong() ?: 0L,
                            lastReceivedAt = (statSnap.get("lastReceivedAt") as? Number)?.toLong() ?: 0L,
                            rotationOrder = (statSnap.get("rotationOrder") as? Number)?.toInt() ?: idx
                        )
                    }
                }

                val splitResult = SplitCalculator.allocateBill(
                    amount = amount,
                    currency = currency,
                    participantUids = distinctParticipants,
                    existingStats = existingStatsMap,
                    calculatedAt = nowMillis
                )

                require(splitResult.allocations.sumOf { it.allocatedMinorUnits } == splitResult.totalMinorUnits) {
                    AppErrorCodes.SAVE_EXPENSE_FAILED
                }

                val allocationMaps = splitResult.allocations.map { alloc ->
                    mapOf(
                        "userId" to alloc.userId,
                        "allocatedMinorUnits" to alloc.allocatedMinorUnits,
                        "allocatedAmount" to alloc.allocatedAmount,
                        "remainderUnits" to alloc.remainderUnits
                    )
                }

                val expenseMap = mutableMapOf<String, Any?>(
                    "groupId" to groupCode,
                    "description" to trimmedDesc,
                    "amount" to currency.toMajorAmount(splitResult.totalMinorUnits),
                    "paidByUid" to payer.userId,
                    "paidByName" to payer.displayName.ifBlank { "Member" },
                    "paidByAvatarData" to payer.avatarData?.takeIf { it.isNotBlank() },
                    "participantUids" to distinctParticipants,
                    "allocations" to allocationMaps,
                    "receiptData" to cleanReceipt,
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                tx.set(expensesCol.document(expenseId), expenseMap)

                splitResult.updatedStats.values.forEach { stat ->
                    tx.set(
                        statsCol.document(stat.userId),
                        mapOf(
                            "userId" to stat.userId,
                            "opportunityCount" to stat.opportunityCount,
                            "receivedUnits" to stat.receivedUnits,
                            "lastReceivedAt" to stat.lastReceivedAt,
                            "rotationOrder" to stat.rotationOrder,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                tx.set(
                    historyCol.document(historyId),
                    mapOf(
                        "expenseId" to expenseId,
                        "groupCode" to groupCode,
                        "originalAmount" to currency.toMajorAmount(splitResult.totalMinorUnits),
                        "totalMinorUnits" to splitResult.totalMinorUnits,
                        "minorUnitsPerMajor" to currency.minorUnitsPerMajor,
                        "currency" to currency.code,
                        "participantUids" to distinctParticipants,
                        "baseMinorUnits" to splitResult.baseMinorUnits,
                        "remainderMinorUnits" to splitResult.remainderUnits,
                        "allocationsSummary" to splitResult.allocations.joinToString(";") {
                            "${it.userId}:${it.allocatedMinorUnits}:+${it.remainderUnits}"
                        },
                        "calculatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(groupRef, mapOf("updatedAt" to FieldValue.serverTimestamp()))
                null
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteExpense(groupCode: String, expenseId: String): Result<Unit> {
        val path = "groups/$groupCode/expenses/$expenseId"
        return try {
            requireUserId()
            val groupRef = db.collection("groups").document(groupCode)
            val expensesCol = groupRef.collection("expenses")
            val historyCol = groupRef.collection("calculationHistory")
            val statsCol = groupRef.collection("remainderStats")

            val remainingExpensesSnap = expensesCol.get().await()
            val historySnap = historyCol.whereEqualTo("expenseId", expenseId).get().await()
            val existingStatsSnap = statsCol.get().await()

            val remainingExpenses = remainingExpensesSnap.documents
                .filter { it.id != expenseId }
                .map { it.toExpense(groupCode) }

            // Recompute cumulative remainder stats from remaining bills that had remainder > 0
            val statsByUser = mutableMapOf<String, MemberRemainderStat>()
            for (exp in remainingExpenses) {
                val hasRemainder = exp.allocations.any { it.remainderUnits > 0 }
                if (!hasRemainder) continue
                exp.allocations.forEachIndexed { idx, alloc ->
                    val prev = statsByUser[alloc.userId]
                    val opp = (prev?.opportunityCount ?: 0L) + 1L
                    val rec = (prev?.receivedUnits ?: 0L) + alloc.remainderUnits.toLong()
                    val lastRec = if (alloc.remainderUnits > 0) {
                        maxOf(prev?.lastReceivedAt ?: 0L, exp.createdAt)
                    } else {
                        prev?.lastReceivedAt ?: 0L
                    }
                    statsByUser[alloc.userId] = MemberRemainderStat(
                        userId = alloc.userId,
                        opportunityCount = opp,
                        receivedUnits = rec,
                        lastReceivedAt = lastRec,
                        rotationOrder = prev?.rotationOrder ?: idx
                    )
                }
            }

            val batch = db.batch()
            batch.delete(expensesCol.document(expenseId))
            historySnap.documents.forEach { batch.delete(it.reference) }
            existingStatsSnap.documents.forEach { statDoc ->
                if (statDoc.id !in statsByUser) {
                    batch.delete(statDoc.reference)
                }
            }
            statsByUser.values.forEach { stat ->
                batch.set(
                    statsCol.document(stat.userId),
                    mapOf(
                        "userId" to stat.userId,
                        "opportunityCount" to stat.opportunityCount,
                        "receivedUnits" to stat.receivedUnits,
                        "lastReceivedAt" to stat.lastReceivedAt,
                        "rotationOrder" to stat.rotationOrder,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(groupRef, mapOf("updatedAt" to FieldValue.serverTimestamp()))
            batch.commit().await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun submitSettlement(
        groupCode: String,
        fromMember: GroupMember,
        toMember: GroupMember,
        amount: Double,
        receiptData: String?,
        note: String,
        autoApprove: Boolean
    ): Result<Unit> {
        val path = "groups/$groupCode/settlements"
        return try {
            val uid = requireUserId()
            require(fromMember.userId != toMember.userId) { AppErrorCodes.SAME_PAYER_RECEIVER }
            require(amount > 0.0 && amount <= 1_000_000_000_000.0) { AppErrorCodes.INVALID_AMOUNT }
            val cleanNote = note.trim().take(200)
            val cleanReceipt = receiptData?.takeIf { it.isNotBlank() }

            val reqId = "settle_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val groupRef = db.collection("groups").document(groupCode)
            val settleRef = groupRef.collection("settlements").document(reqId)

            val settleMap = mutableMapOf<String, Any?>(
                "groupId" to groupCode,
                "fromUid" to fromMember.userId,
                "fromName" to fromMember.displayName.ifBlank { "Member" },
                "fromAvatarData" to fromMember.avatarData?.takeIf { it.isNotBlank() },
                "toUid" to toMember.userId,
                "toName" to toMember.displayName.ifBlank { "Member" },
                "toAvatarData" to toMember.avatarData?.takeIf { it.isNotBlank() },
                "amount" to amount,
                "receiptData" to cleanReceipt,
                "note" to cleanNote,
                "status" to if (autoApprove && uid == toMember.userId) "APPROVED" else "PENDING",
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(settleRef, settleMap)
            batch.update(groupRef, mapOf("updatedAt" to FieldValue.serverTimestamp()))
            batch.commit().await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun respondToSettlementRequest(
        groupCode: String,
        requestId: String,
        approve: Boolean
    ): Result<Unit> {
        val path = "groups/$groupCode/settlements/$requestId"
        return try {
            requireUserId()
            val groupRef = db.collection("groups").document(groupCode)
            val settleRef = groupRef.collection("settlements").document(requestId)

            val batch = db.batch()
            batch.update(
                settleRef,
                mapOf(
                    "status" to if (approve) "APPROVED" else "REJECTED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(groupRef, mapOf("updatedAt" to FieldValue.serverTimestamp()))
            batch.commit().await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun DocumentSnapshot.getTimestampMillis(field: String, fallback: Long = 0L): Long {
        val ts = getTimestamp(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        if (ts != null) return ts.toDate().time
        val rawNum = get(field) as? Number
        return rawNum?.toLong() ?: fallback
    }

    private fun DocumentSnapshot.toUserProfile(): UserProfile = UserProfile(
        userId = getString("userId").orEmpty().ifBlank { id },
        displayName = getString("displayName").orEmpty(),
        shortId = getString("shortId").orEmpty().ifBlank { defaultShortIdForUid(id) },
        avatarData = getString("avatarData"),
        createdAt = getTimestampMillis("createdAt"),
        lastActiveAt = getTimestampMillis("lastActiveAt", getTimestampMillis("updatedAt"))
    )

    private fun DocumentSnapshot.toGroup(password: String?): Group {
        val memberList = (get("memberUids") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val count = (get("memberCount") as? Number)?.toLong() ?: memberList.size.toLong()
        return Group(
            groupCode = getString("groupCode").orEmpty().ifBlank { id },
            name = getString("name").orEmpty(),
            currency = getString("currency").orEmpty().ifBlank { CurrencyOption.LAK.code },
            hasPassword = getBoolean("hasPassword") ?: false,
            password = password,
            avatarData = getString("avatarData"),
            ownerId = getString("ownerId").orEmpty(),
            memberUids = memberList,
            memberCount = count,
            createdAt = getTimestampMillis("createdAt"),
            updatedAt = getTimestampMillis("updatedAt")
        )
    }

    private fun DocumentSnapshot.toGroupMember(): GroupMember = GroupMember(
        userId = getString("userId").orEmpty().ifBlank { id },
        displayName = getString("displayName").orEmpty(),
        shortId = getString("shortId").orEmpty(),
        avatarData = getString("avatarData"),
        role = getString("role").orEmpty().ifBlank { "MEMBER" },
        activeNow = getBoolean("activeNow") ?: true,
        joinedAt = getTimestampMillis("joinedAt")
    )

    private fun DocumentSnapshot.toExpense(fallbackGroupId: String): Expense {
        val participants = (get("participantUids") as? List<*>)
            ?.mapNotNull { it as? String }
            .orEmpty()
        val allocMaps = (get("allocations") as? List<*>)
            ?.mapNotNull { it as? Map<*, *> }
            .orEmpty()
        val allocs = allocMaps.mapNotNull { m ->
            val uId = m["userId"] as? String ?: return@mapNotNull null
            BillAllocation(
                userId = uId,
                allocatedMinorUnits = (m["allocatedMinorUnits"] as? Number)?.toLong() ?: 0L,
                allocatedAmount = (m["allocatedAmount"] as? Number)?.toDouble() ?: 0.0,
                remainderUnits = (m["remainderUnits"] as? Number)?.toInt() ?: 0
            )
        }
        return Expense(
            id = id,
            groupId = getString("groupId").orEmpty().ifBlank { fallbackGroupId },
            description = getString("description").orEmpty(),
            amount = (get("amount") as? Number)?.toDouble() ?: 0.0,
            paidByUid = getString("paidByUid").orEmpty(),
            paidByName = getString("paidByName").orEmpty(),
            paidByAvatarData = getString("paidByAvatarData"),
            participantUids = participants,
            allocations = allocs,
            receiptData = getString("receiptData"),
            createdByUid = getString("createdByUid").orEmpty(),
            createdAt = getTimestampMillis("createdAt"),
            updatedAt = getTimestampMillis("updatedAt")
        )
    }

    private fun DocumentSnapshot.toSettlementRequest(fallbackGroupId: String): SettlementRequest =
        SettlementRequest(
            id = id,
            groupId = getString("groupId").orEmpty().ifBlank { fallbackGroupId },
            fromUid = getString("fromUid").orEmpty(),
            fromName = getString("fromName").orEmpty(),
            fromAvatarData = getString("fromAvatarData"),
            toUid = getString("toUid").orEmpty(),
            toName = getString("toName").orEmpty(),
            toAvatarData = getString("toAvatarData"),
            amount = (get("amount") as? Number)?.toDouble() ?: 0.0,
            receiptData = getString("receiptData"),
            note = getString("note").orEmpty(),
            status = getString("status").orEmpty().ifBlank { "PENDING" },
            createdAt = getTimestampMillis("createdAt"),
            updatedAt = getTimestampMillis("updatedAt")
        )
}
