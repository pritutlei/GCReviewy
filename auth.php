<?php
require_once 'db.php';

$action = $_GET['action'] ?? '';

// ── SIGN UP ──────────────────────────────────────
if ($action === 'signup') {
    $body = getBody();
    $id        = trim($body['id'] ?? '');
    $firstName = trim($body['firstName'] ?? '');
    $lastName  = trim($body['lastName'] ?? '');
    $course    = trim($body['course'] ?? '');
    $block     = trim($body['block'] ?? '');
    $password  = $body['password'] ?? '';

    // Validate
    if (strlen($id) !== 9 || !ctype_digit($id))  respondError('Student ID must be exactly 9 digits');
    if (!$firstName || !$lastName)                respondError('Name is required');
    if (!$course || !$block)                      respondError('Course and block are required');
    if (strlen($password) < 6)                    respondError('Password must be at least 6 characters');

    // Check duplicate
    $stmt = $conn->prepare('SELECT id FROM users WHERE id = ?');
    $stmt->bind_param('s', $id);
    $stmt->execute();
    if ($stmt->get_result()->num_rows > 0) respondError('Student ID already registered');

    // Hash password
    $hash = password_hash($password, PASSWORD_DEFAULT);

    // Insert — no year_level column
    $stmt = $conn->prepare('INSERT INTO users (id, first_name, last_name, course, block, password) VALUES (?,?,?,?,?,?)');
    $stmt->bind_param('ssssss', $id, $firstName, $lastName, $course, $block, $hash);
    if ($stmt->execute()) {
        respond(['success' => true, 'message' => 'Account created successfully']);
    } else {
        respondError('Failed to create account: ' . $conn->error, 500);
    }
}

// ── LOG IN ───────────────────────────────────────
elseif ($action === 'login') {
    $body     = getBody();
    $id       = trim($body['id'] ?? '');
    $password = $body['password'] ?? '';

    if (strlen($id) !== 9) respondError('Invalid Student ID');
    if (!$password)        respondError('Password is required');

    $stmt = $conn->prepare('SELECT * FROM users WHERE id = ?');
    $stmt->bind_param('s', $id);
    $stmt->execute();
    $user = $stmt->get_result()->fetch_assoc();

    if (!$user) respondError('Student ID not found. Please sign up first.');
    if (!password_verify($password, $user['password'])) respondError('Incorrect password.');

    // Return user (without password)
    unset($user['password']);
    respond(['success' => true, 'user' => $user]);
}

else {
    respondError('Unknown action', 404);
}
?>
