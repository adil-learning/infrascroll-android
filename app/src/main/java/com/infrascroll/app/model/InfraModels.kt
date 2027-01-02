package com.infrascroll.app.model

enum class SubjectTrack(
    val displayName: String,
    val badge: String,
    val isV1Active: Boolean
) {
    HCP_TERRAFORM("HCP Terraform", "HCP", true),
    AZURE_TERRAFORM("Azure Terraform", "AZ-TF", true),
    AZURE_DEVOPS("Azure DevOps", "ADO", true),
    JENKINS("Jenkins CI/CD", "JNK", false),
    GITHUB_ACTIONS("GitHub & Actions", "GHA", false),
    GITLAB_CI("GitLab CI/CD", "GLB", false),
    LINUX("Linux Internals", "LNX", false),
    NETWORKING("Cloud Networking", "NET", false),
    AZURE("Azure Administrator", "AZ", true),
    GIT("Git", "GIT", true),
    SDLC("SDLC & DevOps", "SDLC", true),
    BASH("Bash Scripting", "SH", true),
    DOCKER("Docker", "DKR", true),
    KUBERNETES("Kubernetes", "K8S", true),
    OBSERVABILITY("Observability", "OBS", true),
    PYTHON("Python", "PY", true),
    ANSIBLE("Ansible", "ANS", true),
    AWS("AWS", "AWS", true),
    DEVSECOPS("DevSecOps", "SEC", true),
    CAREER("Get hired", "JOB", true)
}

enum class CardType(val label: String) {
    PRODUCTION_FIRE("PROD INCIDENT"),
    CONCEPT_PULSE("DEEP INTERNALS"),
    CODE_BUG_HUNT("SPOT THE BUG"),
    INTERVIEW_TRAP("INTERVIEW DRILL"),
    QUICK_QUIZ("SKILL CHECK")
}

enum class Difficulty(val level: Int, val label: String) {
    ASSOCIATE_REFRESH(1, "Associate Refresh"),
    SENIOR_ENGINEER(2, "Senior DevOps"),
    PRINCIPAL_ARCHITECT(3, "Principal Architect")
}

enum class InterviewPillar(val title: String) {
    STATE_AND_RECOVERY("State Surgery & Drift"),
    HCP_GOVERNANCE("HCP Workspaces & Policy"),
    AZURE_ARCHITECTURE("Cloud Design & Identity"),
    CICD_AUTOMATION("Pipelines & OIDC"),
    LINUX_AND_NET("Linux & Network Plumbing"),
    CONTAINERS("Docker & Kubernetes"),
    OBSERVABILITY("Observability & Alerts"),
    SECURITY("DevSecOps")
}

data class LearningCard(
    val id: String,
    val subject: SubjectTrack,
    val type: CardType,
    val difficulty: Difficulty,
    val pillar: InterviewPillar,
    val hookTitle: String,
    val contextScenario: String,
    val codeSnippet: String? = null,
    val options: List<String> = emptyList(),
    val correctOptionIndex: Int = 0,
    val seniorResolution: String,
    val interviewerNote: String,
    val masteryScore: Float = 0.2f,
    val timesSeen: Int = 0,
    val timesWrong: Int = 0,
    val totalDwellMs: Long = 0L,
    val lastReviewedEpochMs: Long = 0L,
    val isBookmarked: Boolean = false
)

data class DailyActivity(
    val dateIso: String,
    val cardsCompleted: Int = 0,
    val scenariosSolved: Int = 0,
    val xpEarned: Int = 0,
    /** Lessons, labs and drills finished that day. */
    val lessonsCompleted: Int = 0
) {
    val itemsDone: Int get() = cardsCompleted + lessonsCompleted
}
