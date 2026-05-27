<?php
// ── DATABASE CONFIG ──────────────────────────────
// Change these if your XAMPP setup is different
define('DB_HOST', 'localhost');
define('DB_USER', 'root');       // default XAMPP user
define('DB_PASS', '');           // default XAMPP has no password
define('DB_NAME', 'gcreviewy');

$conn = new mysqli(DB_HOST, DB_USER, DB_PASS, DB_NAME);

if ($conn->connect_error) {
    http_response_code(500);
    die(json_encode(['success' => false, 'error' => 'Database connection failed: ' . $conn->connect_error]));
}

$conn->set_charset('utf8mb4');

// ── HELPERS ─────────────────────────────────────
function respond($data) {
    header('Content-Type: application/json');
    echo json_encode($data);
    exit;
}

function respondError($msg, $code = 400) {
    http_response_code($code);
    respond(['success' => false, 'error' => $msg]);
}

function getBody() {
    return json_decode(file_get_contents('php://input'), true) ?? [];
}

// Allow CORS for local dev
header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type');
if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') { http_response_code(200); exit; }
?>
