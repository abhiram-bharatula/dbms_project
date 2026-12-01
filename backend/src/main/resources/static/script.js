/**
 * Landing page role selection router.
 */
function selectRole(role) {
    if (role === "doctor" || role === "receptionist" || role === "admin") {
        window.location.href = `login.html?role=${role}`;
    } else {
        window.location.href = "login.html?role=admin";
    }
}