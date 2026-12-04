package com.ame.smartlivestock.domain

import com.ame.smartlivestock.data.Animal

/**
 * Pedigree-based kinship and inbreeding (Wright / Malécot coefficients), recursive method:
 *   f(a,a) = ½ (1 + F(a))
 *   f(a,b) = ½ [ f(sire(a), b) + f(dam(a), b) ]   where a is not an ancestor of b
 *   F(x)   = f(sire(x), dam(x))
 * Unknown parents contribute 0, so results are lower bounds when the pedigree is incomplete.
 */
class PedigreeEngine(private val animals: Map<Long, Animal>) {
    private val kinMemo = HashMap<Pair<Long, Long>, Double>()
    private val inbMemo = HashMap<Long, Double>()

    fun inbreeding(id: Long): Double {
        inbMemo[id]?.let { return it }
        val a = animals[id]
        val s = a?.sireId
        val d = a?.damId
        val r = if (s == null || d == null) 0.0 else kinship(s, d)
        inbMemo[id] = r
        return r
    }

    /** Kinship of a and b = inbreeding coefficient of their offspring. */
    fun kinship(a: Long, b: Long, depth: Int = 0): Double {
        if (depth > 40) return 0.0
        if (a == b) return 0.5 * (1 + inbreeding(a))
        val key = if (a < b) a to b else b to a
        kinMemo[key]?.let { return it }
        // Expand the individual that is not an ancestor of the other.
        val (x, y) = if (isAncestor(a, b)) b to a else a to b
        val xa = animals[x]
        val r = if (xa == null) 0.0 else 0.5 * (
            (xa.sireId?.let { kinship(it, y, depth + 1) } ?: 0.0) +
                (xa.damId?.let { kinship(it, y, depth + 1) } ?: 0.0)
            )
        kinMemo[key] = r
        return r
    }

    fun isAncestor(candidate: Long, of: Long): Boolean {
        val seen = HashSet<Long>()
        val stack = ArrayDeque<Long>()
        animals[of]?.let { an -> an.sireId?.let(stack::add); an.damId?.let(stack::add) }
        while (stack.isNotEmpty()) {
            val cur = stack.removeLast()
            if (cur == candidate) return true
            if (!seen.add(cur)) continue
            animals[cur]?.let { an -> an.sireId?.let(stack::add); an.damId?.let(stack::add) }
        }
        return false
    }

    /** Number of known ancestors in up to [generations] generations — shows pedigree completeness. */
    fun knownAncestors(id: Long, generations: Int = 3): Int {
        var level = listOfNotNull(id)
        var count = 0
        repeat(generations) {
            val next = level.flatMap { listOfNotNull(animals[it]?.sireId, animals[it]?.damId) }
            count += next.size
            level = next
        }
        return count
    }
}
