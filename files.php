<?php
/**
 * files.php  —  GCReviewy File Manager API
 *
 * GET  ?action=get_files   — fetch files (all or filtered by subject)
 * POST ?action=upload      — upload a file (multipart/form-data)
 * POST ?action=delete      — delete a file record + physical file
 * POST ?action=toggle_vis  — toggle private / public
 */
require_once 'db.php';

$action = $_GET['action'] ?? '';
$method = $_SERVER['REQUEST_METHOD'];

// ════════════════════════════════════════════════════════════════
//  GET FILES
//  Returns the user's own files (any visibility)
//  PLUS public files from classmates with the same course & block
//  Optionally filtered by subject when ?subject= is provided
// ════════════════════════════════════════════════════════════════
if ($action === 'get_files' && $method === 'GET') {

    $ownerId = trim($_GET['owner_id'] ?? '');
    $subject = trim($_GET['subject']  ?? '');

    if (!$ownerId) respondError('owner_id is required');

    // Look up the user's course + block so we can find their classmates
    $u = $conn->prepare('SELECT course, block FROM users WHERE id = ?');
    $u->bind_param('s', $ownerId);
    $u->execute();
    $me = $u->get_result()->fetch_assoc();
    if (!$me) respondError('User not found');

    $course = $me['course'];
    $block  = $me['block'];

    // ── With subject filter ──────────────────────────────────────
    if ($subject !== '' && $subject !== 'all') {
        $stmt = $conn->prepare("
            SELECT
                f.id,
                f.owner_id,
                f.owner_name,
                f.subject,
                f.file_name,
                f.file_size,
                f.file_type,
                f.upload_path,
                f.visibility,
                f.created_at,
                u.first_name,
                u.last_name
            FROM files f
            JOIN users u ON u.id = f.owner_id
            WHERE
                f.subject = ?
                AND (
                    f.owner_id = ?
                    OR (f.visibility = 'public' AND u.course = ? AND u.block = ?)
                )
            ORDER BY f.created_at DESC
        ");
        $stmt->bind_param('ssss', $subject, $ownerId, $course, $block);

    // ── No subject filter — return everything visible ────────────
    } else {
        $stmt = $conn->prepare("
            SELECT
                f.id,
                f.owner_id,
                f.owner_name,
                f.subject,
                f.file_name,
                f.file_size,
                f.file_type,
                f.upload_path,
                f.visibility,
                f.created_at,
                u.first_name,
                u.last_name
            FROM files f
            JOIN users u ON u.id = f.owner_id
            WHERE
                f.owner_id = ?
                OR (f.visibility = 'public' AND u.course = ? AND u.block = ?)
            ORDER BY f.created_at DESC
        ");
        $stmt->bind_param('sss', $ownerId, $course, $block);
    }

    $stmt->execute();
    $files = $stmt->get_result()->fetch_all(MYSQLI_ASSOC);

    respond(['success' => true, 'files' => $files]);
}

// ════════════════════════════════════════════════════════════════
//  UPLOAD FILE
//  Accepts multipart/form-data with fields:
//    owner_id, owner_name, subject, visibility, file
// ════════════════════════════════════════════════════════════════
elseif ($action === 'upload' && $method === 'POST') {

    $ownerId   = trim($_POST['owner_id']   ?? '');
    $ownerName = trim($_POST['owner_name'] ?? '');
    $subject   = trim($_POST['subject']    ?? 'General');
    $vis       = in_array($_POST['visibility'] ?? '', ['private', 'public'])
                 ? $_POST['visibility'] : 'private';

    if (!$ownerId)              respondError('owner_id is required');
    if (!$subject)              respondError('subject is required');
    if (empty($_FILES['file'])) respondError('No file was uploaded');

    $file = $_FILES['file'];

    // Allowed extensions
    $allowed = ['pdf','docx','doc','pptx','ppt','xlsx','xls','txt',
                'png','jpg','jpeg','gif'];
    $ext = strtolower(pathinfo($file['name'], PATHINFO_EXTENSION));
    if (!in_array($ext, $allowed))
        respondError('File type .' . $ext . ' is not allowed.');

    // Max 20 MB
    if ($file['size'] > 20 * 1024 * 1024)
        respondError('File too large — max size is 20 MB.');

    // Create per-user upload directory
    $uploadDir = __DIR__ . '/uploads/' . $ownerId . '/';
    if (!is_dir($uploadDir)) mkdir($uploadDir, 0755, true);

    // Unique safe filename
    $safeName = time() . '_' . preg_replace('/[^a-zA-Z0-9._-]/', '_', $file['name']);
    $destPath = $uploadDir . $safeName;

    if (!move_uploaded_file($file['tmp_name'], $destPath))
        respondError('Upload failed — could not save the file.', 500);

    // Human-readable size
    $kb      = round($file['size'] / 1024);
    $sizeStr = $kb >= 1024
               ? round($kb / 1024, 1) . ' MB'
               : $kb . ' KB';

    $relPath = 'uploads/' . $ownerId . '/' . $safeName;

    // Save record to database
    $ins = $conn->prepare(
        'INSERT INTO files
            (owner_id, owner_name, subject, file_name, file_size, file_type, upload_path, visibility)
         VALUES (?, ?, ?, ?, ?, ?, ?, ?)'
    );
    $ins->bind_param(
        'ssssssss',
        $ownerId, $ownerName, $subject,
        $file['name'], $sizeStr, $ext, $relPath, $vis
    );
    if (!$ins->execute())
        respondError('Database error: ' . $conn->error, 500);

    $newId = $conn->insert_id;

    // Fetch the full row so the frontend gets created_at etc.
    $sel = $conn->prepare('SELECT * FROM files WHERE id = ?');
    $sel->bind_param('i', $newId);
    $sel->execute();
    $row = $sel->get_result()->fetch_assoc();

    respond(['success' => true, 'file' => $row]);
}

// ════════════════════════════════════════════════════════════════
//  DELETE FILE  (owner only)
// ════════════════════════════════════════════════════════════════
elseif ($action === 'delete' && $method === 'POST') {

    $b      = getBody();
    $fileId = intval($b['file_id'] ?? 0);
    $oid    = trim($b['owner_id'] ?? '');

    if (!$fileId || !$oid) respondError('file_id and owner_id are required');

    // Fetch path before deleting
    $sel = $conn->prepare('SELECT upload_path FROM files WHERE id = ? AND owner_id = ?');
    $sel->bind_param('is', $fileId, $oid);
    $sel->execute();
    $row = $sel->get_result()->fetch_assoc();
    if (!$row) respondError('File not found or you are not the owner');

    // Delete the physical file
    $fullPath = __DIR__ . '/' . $row['upload_path'];
    if (file_exists($fullPath)) @unlink($fullPath);

    // Delete the database record
    $del = $conn->prepare('DELETE FROM files WHERE id = ? AND owner_id = ?');
    $del->bind_param('is', $fileId, $oid);
    $del->execute();

    respond(['success' => true]);
}

// ════════════════════════════════════════════════════════════════
//  TOGGLE VISIBILITY  (owner only)
// ════════════════════════════════════════════════════════════════
elseif ($action === 'toggle_vis' && $method === 'POST') {

    $b      = getBody();
    $fileId = intval($b['file_id'] ?? 0);
    $oid    = trim($b['owner_id'] ?? '');
    $vis    = in_array($b['visibility'] ?? '', ['private', 'public'])
              ? $b['visibility'] : 'private';

    if (!$fileId || !$oid) respondError('file_id and owner_id are required');

    $upd = $conn->prepare('UPDATE files SET visibility = ? WHERE id = ? AND owner_id = ?');
    $upd->bind_param('sis', $vis, $fileId, $oid);
    $upd->execute();

    if ($upd->affected_rows === 0)
        respondError('File not found or you are not the owner');

    respond(['success' => true, 'visibility' => $vis]);
}

else {
    respondError('Unknown action', 404);
}
?>
