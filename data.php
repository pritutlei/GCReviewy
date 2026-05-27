<?php
require_once 'db.php';

$action = $_GET['action'] ?? '';
$method = $_SERVER['REQUEST_METHOD'];

// ── GET TASKS ─────────────────────────────────────
if ($action === 'get_tasks' && $method === 'GET') {
    $ownerId = $_GET['owner_id'] ?? '';
    if (!$ownerId) respondError('owner_id required');
    $stmt = $conn->prepare('SELECT * FROM tasks WHERE owner_id = ? ORDER BY created_at ASC');
    $stmt->bind_param('s', $ownerId);
    $stmt->execute();
    respond(['success' => true, 'tasks' => $stmt->get_result()->fetch_all(MYSQLI_ASSOC)]);
}

// ── ADD TASK ─────────────────────────────────────
elseif ($action === 'add_task' && $method === 'POST') {
    $body    = getBody();
    $ownerId = $body['owner_id'] ?? '';
    $text    = trim($body['text'] ?? '');
    if (!$ownerId || !$text) respondError('Missing params');
    $stmt = $conn->prepare('INSERT INTO tasks (owner_id, task_text) VALUES (?,?)');
    $stmt->bind_param('ss', $ownerId, $text);
    $stmt->execute();
    respond(['success' => true, 'task_id' => $conn->insert_id]);
}

// ── TOGGLE TASK ───────────────────────────────────
elseif ($action === 'toggle_task' && $method === 'POST') {
    $body    = getBody();
    $taskId  = intval($body['task_id'] ?? 0);
    $ownerId = $body['owner_id'] ?? '';
    $done    = intval($body['done'] ?? 0);
    $stmt = $conn->prepare('UPDATE tasks SET is_done = ? WHERE id = ? AND owner_id = ?');
    $stmt->bind_param('iis', $done, $taskId, $ownerId);
    $stmt->execute();
    respond(['success' => true]);
}

// ── DELETE TASK ───────────────────────────────────
elseif ($action === 'delete_task' && $method === 'POST') {
    $body    = getBody();
    $taskId  = intval($body['task_id'] ?? 0);
    $ownerId = $body['owner_id'] ?? '';
    $stmt = $conn->prepare('DELETE FROM tasks WHERE id = ? AND owner_id = ?');
    $stmt->bind_param('is', $taskId, $ownerId);
    $stmt->execute();
    respond(['success' => true]);
}

// ── LOG SESSION ───────────────────────────────────
elseif ($action === 'log_session' && $method === 'POST') {
    $body    = getBody();
    $ownerId = $body['owner_id'] ?? '';
    $type    = $body['type'] ?? 'focus';
    $mins    = intval($body['mins'] ?? 25);
    $stmt = $conn->prepare('INSERT INTO sessions_log (owner_id, session_type, study_mins) VALUES (?,?,?)');
    $stmt->bind_param('ssi', $ownerId, $type, $mins);
    $stmt->execute();
    respond(['success' => true]);
}

// ── GET STATS ─────────────────────────────────────
elseif ($action === 'get_stats' && $method === 'GET') {
    $ownerId = $_GET['owner_id'] ?? '';
    if (!$ownerId) respondError('owner_id required');

    // Sessions today
    $stmt = $conn->prepare("SELECT COUNT(*) AS cnt, COALESCE(SUM(study_mins),0) AS total_mins FROM sessions_log WHERE owner_id = ? AND DATE(logged_at) = CURDATE()");
    $stmt->bind_param('s', $ownerId);
    $stmt->execute();
    $row = $stmt->get_result()->fetch_assoc();

    // File count
    $stmt2 = $conn->prepare('SELECT COUNT(*) AS cnt FROM files WHERE owner_id = ?');
    $stmt2->bind_param('s', $ownerId);
    $stmt2->execute();
    $fRow = $stmt2->get_result()->fetch_assoc();

    // FC count
    $stmt3 = $conn->prepare('SELECT COUNT(*) AS cnt FROM flashcard_sets WHERE owner_id = ?');
    $stmt3->bind_param('s', $ownerId);
    $stmt3->execute();
    $fcRow = $stmt3->get_result()->fetch_assoc();

    respond(['success' => true, 'sessions' => intval($row['cnt']), 'study_mins' => intval($row['total_mins']), 'file_count' => intval($fRow['cnt']), 'fc_count' => intval($fcRow['cnt'])]);
}

// ── GET SUBJECTS FOR A COURSE ─────────────────────────────────
// Called on login with ?action=get_subjects&course=BSCS
// Returns all subjects assigned to that course from the DB
elseif ($action === 'get_subjects' && $method === 'GET') {
    $course = trim($_GET['course'] ?? '');
    if (!$course) respondError('course is required');

    $stmt = $conn->prepare(
        'SELECT name, color FROM subjects WHERE course = ? ORDER BY sort_order ASC'
    );
    $stmt->bind_param('s', $course);
    $stmt->execute();
    $rows = $stmt->get_result()->fetch_all(MYSQLI_ASSOC);

    respond(['success' => true, 'subjects' => $rows]);
}

else {
    respondError('Unknown action', 404);
}
?>
