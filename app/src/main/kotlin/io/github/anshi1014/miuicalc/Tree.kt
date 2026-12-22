package io.github.anshi1014.miuicalc

/** 二维算式的树：一行里有字符，也有分数、根号这类带空格位的结构。 */
enum class T(val slots: Int) { CH(0), VAR(0), FN(0), FRAC(2), MIXED(3), POW(1), SQRT(1), ROOT(2), ABS(1), LOGB(2), SCI(1) }

class Row(var up: Node? = null, var k: Int = 0) {
    val id = Ids.next()
    val c = ArrayList<Node>()
    fun put(i: Int, n: Node) { n.at = this; c.add(i, n) }
}

class Node(val t: T, val v: String = "", from: List<List<Node>> = emptyList()) {
    val id = Ids.next()
    var at: Row? = null
    var ix = 0
    val s: List<Row> = List(t.slots) { k -> Row(this, k).also { r -> from.getOrNull(k)?.forEach { n -> r.put(r.c.size, n.copy()) } } }
    fun copy(): Node = Node(t, v, s.map { it.c })
    fun isCh(set: String) = t == T.CH && v.length == 1 && v[0] in set
}

object Ids { private var n = 0; fun next() = ++n }

fun ch(v: String) = Node(T.CH, v)
fun chars(s: String): List<Node> = s.map { ch(it.toString()) }
fun rowOf(c: List<Node>) = Row().also { r -> c.forEach { r.put(r.c.size, it.copy()) } }

fun toText(c: List<Node>): String {
    fun g(r: Row): String { val s = toText(r.c); return if (s.all { it.isDigit() || it in ".,πe" }) s else "($s)" }
    return c.joinToString("") { n ->
        when (n.t) {
            T.CH, T.VAR -> n.v
            T.FN -> if (n.v[0] == 'a') n.v.drop(1) + "⁻¹(" else n.v + "("
            T.FRAC -> g(n.s[0]) + "/" + g(n.s[1])
            T.MIXED -> g(n.s[0]) + " " + g(n.s[1]) + "/" + g(n.s[2])
            T.POW -> "^" + g(n.s[0])
            T.SCI -> "×10^" + g(n.s[0])
            T.SQRT -> "√" + g(n.s[0])
            T.ROOT -> g(n.s[0]) + "√" + g(n.s[1])
            T.ABS -> "|" + toText(n.s[0].c) + "|"
            T.LOGB -> "log_" + g(n.s[0]) + "(" + toText(n.s[1].c) + ")"
        }
    }
}

/** 记住一行现在有哪些项。还原时放回同一批项，所以画面上没变的字不会跳动 */
class Mem(private val row: Row, private val items: List<Pair<Node, List<Mem>>>) {
    fun put(): Row { row.c.clear(); for ((n, m) in items) { m.forEach { it.put() }; row.put(row.c.size, n) }; return row }
    val empty get() = items.isEmpty()
    fun same(r: Row): Boolean = r === row && r.c.size == items.size && items.indices.all { i -> r.c[i] === items[i].first && items[i].second.indices.all { k -> items[i].second[k].same(r.c[i].s[k]) } }
}
fun memOf(r: Row): Mem = Mem(r, r.c.map { n -> n to n.s.map(::memOf) })

/** 光标和编辑动作 */
class Editor {
    var root = Row(); private set
    var row = root
    var i = 0
    val empty get() = root.c.isEmpty()

    fun reset(c: List<Node> = emptyList()) { root = rowOf(c); row = root; i = root.c.size }
    fun restore(m: Mem, at: Row, k: Int) { root = m.put(); row = at; i = k }
    fun ins(n: Node): Node { row.put(i++, n); return n }
    fun into(n: Node, k: Int, end: Boolean = false) { row = n.s[k]; i = if (end) row.c.size else 0 }
    fun type(s: String) { for (x in s) ins(ch(x.toString())) }
    fun nodes(c: List<Node>) { c.forEach { ins(it.copy()) } }

    /** 取光标前面那一整项，给分数当分子 */
    private fun grab(): List<Node> {
        val c = row.c; var j = i; var d = 0
        while (j > 0) {
            val n = c[j - 1]
            if (n.isCh(")")) d++
            else if (n.isCh("(") || n.t == T.FN) { if (d == 0) break; d-- }
            else if (d == 0 && n.isCh("+−×÷CP")) break
            j--
        }
        return if (d != 0) emptyList() else take(j)
    }
    private fun take(j: Int): List<Node> { val sub = row.c.subList(j, i); val g = sub.toList(); sub.clear(); i = j; return g }

    fun struct(t: T) {
        val g = when (t) {
            T.FRAC -> grab()
            T.MIXED -> { var j = i; while (j > 0 && row.c[j - 1].isCh("0123456789")) j--; take(j) }
            else -> emptyList()
        }
        val n = ins(Node(t)); g.forEachIndexed { k, x -> n.s[0].put(k, x) }
        into(n, if (g.isEmpty()) 0 else 1)
    }
    fun power(s: String = "") { into(ins(Node(T.POW)), 0); if (s.isNotEmpty()) { type(s); out() } }
    fun out() { val n = row.up ?: return; row = n.at!!; i = row.c.indexOf(n) + 1 }

    fun left() {
        if (i > 0) { val n = row.c[i - 1]; if (n.s.isNotEmpty()) into(n, n.s.size - 1, true) else i--; return }
        val u = row.up ?: return
        if (row.k > 0) into(u, row.k - 1, true) else { row = u.at!!; i = row.c.indexOf(u) }
    }
    fun right() {
        if (i < row.c.size) { val n = row.c[i]; if (n.s.isNotEmpty()) into(n, 0) else i++; return }
        val u = row.up ?: return
        if (row.k < u.s.size - 1) into(u, row.k + 1) else out()
    }
    fun back() {
        if (i > 0) {
            val n = row.c[i - 1]
            if (n.s.any { it.c.isNotEmpty() }) { into(n, n.s.size - 1, true); return }
            row.c.removeAt(--i); return
        }
        val u = row.up ?: return
        if (row.k > 0 && row.c.isNotEmpty()) { into(u, row.k - 1, true); return }
        val p = u.at!!; val j = p.c.indexOf(u); val before = u.s.take(row.k).sumOf { it.c.size }
        val all = u.s.flatMap { it.c }; p.c.removeAt(j); all.forEachIndexed { k, x -> p.put(j + k, x) }
        row = p; i = j + before
    }
}
