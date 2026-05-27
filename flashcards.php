<?php
/**
 * flashcards.php
 * Full CRUD API for Flashcard Sets and Cards.
 *
 * ?action=get_sets    GET  — get all sets visible to the user
 * ?action=create_set  POST — create a new set + its cards
 * ?action=update_set  POST — edit title/subject/visibility
 * ?action=delete_set  POST — delete a set (cards deleted via CASCADE)
 * ?action=toggle_vis  POST — toggle private/public
 * ?action=add_card    POST — add one card to a set
 * ?action=edit_card   POST — edit a card's question/answer
 * ?action=delete_card POST — delete one card
 */
require_once 'db.php';

$action = $_GET['action'] ?? '';
$method = $_SERVER['REQUEST_METHOD'];

// ── GET SETS ─────────────────────────────────────────────────
if ($action === 'get_sets' && $method === 'GET') {
    $ownerId = $_GET['owner_id'] ?? '';
    if (!$ownerId) respondError('owner_id is required');

    // Get user's course + block so we can show classmates' public sets
    $u = $conn->prepare('SELECT course, block FROM users WHERE id = ?');
    $u->bind_param('s', $ownerId);
    $u->execute();
    $me = $u->get_result()->fetch_assoc();
    if (!$me) respondError('User not found');

    // Own sets (any) + public sets from same course & block
    $s = $conn->prepare("
        SELECT fs.*,
               u.first_name, u.last_name,
               (SELECT COUNT(*) FROM flashcards f WHERE f.set_id=fs.id) AS card_count
        FROM flashcard_sets fs
        JOIN users u ON u.id = fs.owner_id
        WHERE fs.owner_id = ?
           OR (fs.visibility='public' AND u.course=? AND u.block=?)
        ORDER BY fs.created_at DESC
    ");
    $s->bind_param('sss', $ownerId, $me['course'], $me['block']);
    $s->execute();
    $sets = $s->get_result()->fetch_all(MYSQLI_ASSOC);

    // Attach cards to each set
    foreach ($sets as &$set) {
        $c = $conn->prepare('SELECT * FROM flashcards WHERE set_id=? ORDER BY card_order');
        $c->bind_param('i', $set['id']);
        $c->execute();
        $set['cards'] = $c->get_result()->fetch_all(MYSQLI_ASSOC);
    }
    respond(['success' => true, 'sets' => $sets]);
}

// ── CREATE SET ───────────────────────────────────────────────
elseif ($action === 'create_set' && $method === 'POST') {
    $b       = getBody();
    $oid     = $b['owner_id']   ?? '';
    $oname   = $b['owner_name'] ?? '';
    $title   = trim($b['title']   ?? '');
    $subject = trim($b['subject'] ?? '');
    $vis     = in_array($b['visibility'] ?? '', ['private','public']) ? $b['visibility'] : 'private';
    $cards   = $b['cards'] ?? [];

    if (!$oid)           respondError('owner_id required');
    if (!$title)         respondError('Title required');
    if (empty($cards))   respondError('At least one card required');

    $s = $conn->prepare('INSERT INTO flashcard_sets (owner_id,owner_name,title,subject,visibility) VALUES (?,?,?,?,?)');
    $s->bind_param('sssss', $oid, $oname, $title, $subject, $vis);
    if (!$s->execute()) respondError('DB error: '.$conn->error, 500);
    $setId = $conn->insert_id;

    $sc = $conn->prepare('INSERT INTO flashcards (set_id,question,answer,card_order) VALUES (?,?,?,?)');
    foreach ($cards as $i => $card) {
        $q = trim($card['question'] ?? '');
        $a = trim($card['answer']   ?? '');
        if (!$q && !$a) continue;
        $sc->bind_param('issi', $setId, $q, $a, $i);
        $sc->execute();
    }
    respond(['success' => true, 'set_id' => $setId]);
}

// ── UPDATE SET ───────────────────────────────────────────────
elseif ($action === 'update_set' && $method === 'POST') {
    $b     = getBody();
    $setId = intval($b['set_id'] ?? 0);
    $oid   = $b['owner_id'] ?? '';
    $title = trim($b['title'] ?? '');
    $subj  = trim($b['subject'] ?? '');
    $vis   = in_array($b['visibility'] ?? '', ['private','public']) ? $b['visibility'] : 'private';

    if (!$setId || !$oid) respondError('set_id and owner_id required');
    if (!$title)          respondError('Title cannot be empty');

    $s = $conn->prepare('UPDATE flashcard_sets SET title=?,subject=?,visibility=? WHERE id=? AND owner_id=?');
    $s->bind_param('sssis', $title, $subj, $vis, $setId, $oid);
    $s->execute();
    respond(['success' => true]);
}

// ── DELETE SET ───────────────────────────────────────────────
elseif ($action === 'delete_set' && $method === 'POST') {
    $b     = getBody();
    $setId = intval($b['set_id'] ?? 0);
    $oid   = $b['owner_id'] ?? '';

    if (!$setId || !$oid) respondError('set_id and owner_id required');

    $s = $conn->prepare('DELETE FROM flashcard_sets WHERE id=? AND owner_id=?');
    $s->bind_param('is', $setId, $oid);
    $s->execute();

    if ($s->affected_rows > 0) respond(['success' => true]);
    else respondError('Not found or not authorized');
}

// ── TOGGLE VISIBILITY ────────────────────────────────────────
elseif ($action === 'toggle_vis' && $method === 'POST') {
    $b     = getBody();
    $setId = intval($b['set_id'] ?? 0);
    $oid   = $b['owner_id'] ?? '';
    $vis   = in_array($b['visibility'] ?? '', ['private','public']) ? $b['visibility'] : 'private';

    if (!$setId || !$oid) respondError('set_id and owner_id required');

    $s = $conn->prepare('UPDATE flashcard_sets SET visibility=? WHERE id=? AND owner_id=?');
    $s->bind_param('sis', $vis, $setId, $oid);
    $s->execute();
    respond(['success' => true, 'visibility' => $vis]);
}

// ── ADD CARD ─────────────────────────────────────────────────
elseif ($action === 'add_card' && $method === 'POST') {
    $b    = getBody();
    $sid  = intval($b['set_id'] ?? 0);
    $oid  = $b['owner_id'] ?? '';
    $q    = trim($b['question'] ?? '');
    $a    = trim($b['answer']   ?? '');

    if (!$sid || !$oid) respondError('set_id and owner_id required');
    if (!$q || !$a)     respondError('Question and answer required');

    // Verify ownership
    $chk = $conn->prepare('SELECT id FROM flashcard_sets WHERE id=? AND owner_id=?');
    $chk->bind_param('is', $sid, $oid);
    $chk->execute();
    if (!$chk->get_result()->num_rows) respondError('Not authorized');

    $ord = $conn->prepare('SELECT COALESCE(MAX(card_order),0)+1 AS n FROM flashcards WHERE set_id=?');
    $ord->bind_param('i', $sid);
    $ord->execute();
    $n = $ord->get_result()->fetch_assoc()['n'];

    $s = $conn->prepare('INSERT INTO flashcards (set_id,question,answer,card_order) VALUES (?,?,?,?)');
    $s->bind_param('issi', $sid, $q, $a, $n);
    $s->execute();
    respond(['success' => true, 'card_id' => $conn->insert_id]);
}

// ── EDIT CARD ────────────────────────────────────────────────
elseif ($action === 'edit_card' && $method === 'POST') {
    $b   = getBody();
    $cid = intval($b['card_id'] ?? 0);
    $oid = $b['owner_id'] ?? '';
    $q   = trim($b['question'] ?? '');
    $a   = trim($b['answer']   ?? '');

    if (!$cid || !$oid) respondError('card_id and owner_id required');
    if (!$q || !$a)     respondError('Question and answer required');

    $s = $conn->prepare(
        'UPDATE flashcards c JOIN flashcard_sets fs ON fs.id=c.set_id
         SET c.question=?,c.answer=? WHERE c.id=? AND fs.owner_id=?'
    );
    $s->bind_param('ssis', $q, $a, $cid, $oid);
    $s->execute();

    if ($s->affected_rows > 0) respond(['success' => true]);
    else respondError('Card not found or not authorized');
}

// ── DELETE CARD ──────────────────────────────────────────────
elseif ($action === 'delete_card' && $method === 'POST') {
    $b   = getBody();
    $cid = intval($b['card_id'] ?? 0);
    $oid = $b['owner_id'] ?? '';

    if (!$cid || !$oid) respondError('card_id and owner_id required');

    $s = $conn->prepare(
        'DELETE c FROM flashcards c JOIN flashcard_sets fs ON fs.id=c.set_id
         WHERE c.id=? AND fs.owner_id=?'
    );
    $s->bind_param('is', $cid, $oid);
    $s->execute();

    if ($s->affected_rows > 0) respond(['success' => true]);
    else respondError('Not found or not authorized');
}

else { respondError('Unknown action', 404); }
?>
