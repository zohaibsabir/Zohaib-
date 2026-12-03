package com.example.data

import com.example.model.CefrLevel
import com.example.model.ConversationTopic
import com.example.model.DailyLessonContent
import com.example.model.DailyQuizQuestion
import com.example.model.IeltsScenario
import com.example.model.InterviewRole
import com.example.model.PronunciationPrompt
import com.example.model.TopicCategory
import com.example.model.VocabularyWord

object SpeakMateCurriculum {

    val ageRanges = listOf("13-17", "18-24", "25-34", "35-44", "45+")

    val nativeLanguages = listOf(
        "Urdu", "Hindi", "Bengali", "Arabic", "Punjabi", "Pashto", "Sindhi", "Other"
    )

    val learningGoals = listOf(
        "Speaking fluency",
        "Job interview",
        "Daily conversation",
        "Office English",
        "Travel English",
        "IELTS preparation",
        "Vocabulary",
        "Grammar",
        "Pronunciation"
    )

    val dailyMinuteOptions = listOf(5L, 10L, 15L, 30L)

    val topicCategories: List<TopicCategory> = listOf(
        TopicCategory(
            id = "daily_life",
            title = "Daily Life",
            subtitle = "Everyday routines, family, food & hobbies",
            topics = listOf(
                ConversationTopic("dl_morning", "daily_life", "Morning routine", "Good morning! Walk me through your usual morning routine from waking up to leaving home.", CefrLevel.A1),
                ConversationTopic("dl_family", "daily_life", "Family", "Tell me a little about your family and who you are closest to.", CefrLevel.A1),
                ConversationTopic("dl_friends", "daily_life", "Friends", "How did you meet your best friend, and what do you usually enjoy doing together?", CefrLevel.A2),
                ConversationTopic("dl_food", "daily_life", "Food", "What is your favorite home-cooked meal, and how is it prepared?", CefrLevel.A2),
                ConversationTopic("dl_shopping", "daily_life", "Shopping", "Imagine you are shopping for a gift or new clothes. What did you buy recently?", CefrLevel.A2),
                ConversationTopic("dl_weekend", "daily_life", "Weekend", "How did you spend your last weekend? Did you relax or go somewhere?", CefrLevel.B1),
                ConversationTopic("dl_hobbies", "daily_life", "Hobbies", "What hobby helps you unwind after a busy day, and why do you enjoy it?", CefrLevel.B1)
            )
        ),
        TopicCategory(
            id = "professional",
            title = "Professional",
            subtitle = "Workplace communication, meetings & clients",
            topics = listOf(
                ConversationTopic("pr_office", "professional", "Office conversation", "Hi! How is work going this week? What project are you focusing on right now?", CefrLevel.B1),
                ConversationTopic("pr_meetings", "professional", "Meetings", "Let's practice a team stand-up meeting. Can you share your progress and any blockers?", CefrLevel.B1),
                ConversationTopic("pr_emails", "professional", "Emails", "Tell me about an important message you need to send to a colleague or client, and let's phrase it politely.", CefrLevel.B1, proOnly = true),
                ConversationTopic("pr_manager", "professional", "Talking to manager", "Imagine I am your manager. Tell me about a challenge at work and the solution you propose.", CefrLevel.B2, proOnly = true),
                ConversationTopic("pr_customers", "professional", "Talking to customers", "Hello, I'm a customer who received a delayed order. How would you calm me down and help me?", CefrLevel.B2, proOnly = true),
                ConversationTopic("pr_presentations", "professional", "Presentations", "Imagine you are starting a 2-minute presentation to your team. Introduce your main idea clearly.", CefrLevel.C1, proOnly = true)
            )
        ),
        TopicCategory(
            id = "travel",
            title = "Travel",
            subtitle = "Airports, hotels, dining & getting around",
            topics = listOf(
                ConversationTopic("tr_airport", "travel", "Airport", "Welcome to the check-in counter! Where are you flying today, and do you have any bags to check?", CefrLevel.A2),
                ConversationTopic("tr_hotel", "travel", "Hotel", "Good evening, welcome to Grand Horizon Hotel! How can I help with your reservation?", CefrLevel.A2),
                ConversationTopic("tr_restaurant", "travel", "Restaurant", "Welcome! Here is the menu. Would you like to hear today's specials or order a drink first?", CefrLevel.A2),
                ConversationTopic("tr_taxi", "travel", "Taxi", "Hello! Where are we heading today? Is there a specific route you prefer?", CefrLevel.A1),
                ConversationTopic("tr_directions", "travel", "Asking directions", "Excuse me, you look like you're looking for a place nearby. Where are you trying to go?", CefrLevel.A2)
            )
        ),
        TopicCategory(
            id = "social",
            title = "Social",
            subtitle = "Meeting people, small talk & confidence",
            topics = listOf(
                ConversationTopic("so_meeting", "social", "Meeting someone", "Hi there! I don't think we've met before. I'm Alex—what's your name and what brings you here?", CefrLevel.A1),
                ConversationTopic("so_friends", "social", "Making friends", "It's great talking to you! What kind of music, sports, or shows do you like?", CefrLevel.A2),
                ConversationTopic("so_small_talk", "social", "Small talk", "The weather has been so unpredictable lately! How has your week been treating you?", CefrLevel.B1),
                ConversationTopic("so_intro", "social", "Introducing yourself", "Please introduce yourself as if you just joined a new study group or community event.", CefrLevel.A2)
            )
        ),
        TopicCategory(
            id = "job_interview",
            title = "Job Interview",
            subtitle = "Key hiring questions & confident answers",
            topics = listOf(
                ConversationTopic("ji_about", "job_interview", "Tell me about yourself", "Thank you for coming in today. To start, could you tell me about yourself and your background?", CefrLevel.B1),
                ConversationTopic("ji_strengths", "job_interview", "Strengths", "What would you say are your two strongest professional skills, with a quick example?", CefrLevel.B1),
                ConversationTopic("ji_weaknesses", "job_interview", "Weaknesses", "What is one area you are currently working to improve, and how are you handling it?", CefrLevel.B2, proOnly = true),
                ConversationTopic("ji_experience", "job_interview", "Experience", "Tell me about a past project or achievement you are proud of.", CefrLevel.B2, proOnly = true),
                ConversationTopic("ji_salary", "job_interview", "Salary expectations", "What are your salary expectations for this role, and what matters most to you?", CefrLevel.B2, proOnly = true),
                ConversationTopic("ji_hire", "job_interview", "Why should we hire you?", "Why do you believe you are the right fit for our team compared to other candidates?", CefrLevel.C1, proOnly = true)
            )
        )
    )

    val pronunciationPrompts: List<PronunciationPrompt> = listOf(
        PronunciationPrompt(
            id = "p1",
            sentence = "Could you please help me?",
            phoneticHint = "/kʊd juː pliːz help miː/",
            difficultWords = listOf("Could", "please", "help"),
            level = CefrLevel.A1
        ),
        PronunciationPrompt(
            id = "p2",
            sentence = "I would like to schedule a meeting for tomorrow morning.",
            phoneticHint = "/aɪ wʊd laɪk tuː ˈʃedʒuːl ə ˈmiːtɪŋ fɔːr təˈmɒrəʊ ˈmɔːrnɪŋ/",
            difficultWords = listOf("schedule", "tomorrow", "morning"),
            level = CefrLevel.B1
        ),
        PronunciationPrompt(
            id = "p3",
            sentence = "Thank you for the opportunity to introduce myself today.",
            phoneticHint = "/θæŋk juː fɔːr ði ˌɒpərˈtjuːnəti tuː ˌɪntrəˈdjuːs maɪˈself/",
            difficultWords = listOf("Thank", "opportunity", "introduce"),
            level = CefrLevel.B1
        ),
        PronunciationPrompt(
            id = "p4",
            sentence = "Actually, I went to the office yesterday and finished the report.",
            phoneticHint = "/ˈæktʃuəli aɪ went tuː ði ˈɒfɪs ˈjestərdeɪ/",
            difficultWords = listOf("Actually", "yesterday", "finished"),
            level = CefrLevel.A2
        ),
        PronunciationPrompt(
            id = "p5",
            sentence = "Although the project was challenging, our collaboration succeeded.",
            phoneticHint = "/ɔːlˈðəʊ ðə ˈprɒdʒekt wɒz ˈtʃælɪndʒɪŋ/",
            difficultWords = listOf("Although", "challenging", "collaboration"),
            level = CefrLevel.B2
        )
    )

    val starterVocabulary: List<VocabularyWord> = listOf(
        VocabularyWord(
            word = "Introduce",
            pronunciation = "/ˌɪntrəˈdjuːs/",
            englishMeaning = "To tell someone your name or present a person or topic for the first time.",
            urduMeaning = "Taaruf karwana",
            exampleSentence = "Let me introduce myself before we start the meeting.",
            difficultyLevel = "A2"
        ),
        VocabularyWord(
            word = "Experience",
            pronunciation = "/ɪkˈspɪəriəns/",
            englishMeaning = "Knowledge or skill gained by doing a job or activity over time.",
            urduMeaning = "Tajurba",
            exampleSentence = "I have three years of experience in customer support.",
            difficultyLevel = "B1"
        ),
        VocabularyWord(
            word = "Profession",
            pronunciation = "/prəˈfeʃən/",
            englishMeaning = "A paid occupation that requires training, education, or skill.",
            urduMeaning = "Pesha / Rozgar",
            exampleSentence = "Teaching is a respected profession around the world.",
            difficultyLevel = "B1"
        ),
        VocabularyWord(
            word = "Interested",
            pronunciation = "/ˈɪntrəstɪd/",
            englishMeaning = "Wanting to learn more about or take part in something.",
            urduMeaning = "Dilchaspi rakhne wala",
            exampleSentence = "I am very interested in improving my spoken English.",
            difficultyLevel = "A2"
        ),
        VocabularyWord(
            word = "Improve",
            pronunciation = "/ɪmˈpruːv/",
            englishMeaning = "To become better or make something better.",
            urduMeaning = "Behtar banana / Sudharna",
            exampleSentence = "Daily 10-minute speaking practice helps you improve fast.",
            difficultyLevel = "A2"
        ),
        VocabularyWord(
            word = "Confident",
            pronunciation = "/ˈkɒnfɪdənt/",
            englishMeaning = "Feeling sure about your own abilities and communication.",
            urduMeaning = "Pur-aitmad",
            exampleSentence = "She sounded confident during her job interview.",
            difficultyLevel = "B1"
        ),
        VocabularyWord(
            word = "Schedule",
            pronunciation = "/ˈʃedʒuːl/",
            englishMeaning = "A plan of times when events or tasks will happen.",
            urduMeaning = "Waqt ka nizam / Time table",
            exampleSentence = "Could we schedule our call for 4 PM Dubai time?",
            difficultyLevel = "B1"
        ),
        VocabularyWord(
            word = "Collaborate",
            pronunciation = "/kəˈlæbəreɪt/",
            englishMeaning = "To work together with others toward a shared goal.",
            urduMeaning = "Mil kar kaam karna",
            exampleSentence = "Freelancers often collaborate with international clients.",
            difficultyLevel = "B2"
        )
    )

    val dailyLessons: List<DailyLessonContent> = listOf(
        DailyLessonContent(
            dayNumber = 1,
            topicTitle = "Introducing Yourself",
            grammarFocus = "Present Simple",
            grammarTipEn = "Use Present Simple for facts, jobs, and daily habits (e.g., 'I work in Lahore' or 'I am a student').",
            grammarTipUr = "Rozmarra ki aadaton, kaam aur haqaiq ke liye Present Simple use karein (maslan: 'I work in Lahore' ya 'I live with my family').",
            speakingPrompt = "Tell me about yourself: your name, where you live, what you do, and one goal you have.",
            vocabulary = starterVocabulary.take(5),
            quizQuestions = listOf(
                DailyQuizQuestion(
                    "Which sentence uses Present Simple correctly?",
                    listOf("I am live in Karachi.", "I live in Karachi.", "I living in Karachi.", "I lived in Karachi daily."),
                    1,
                    "Use base verb 'live' for facts about where you stay now.",
                    "Abhi rehne ki jagah batane ke liye 'I live' sahi hai."
                ),
                DailyQuizQuestion(
                    "Choose the best word: 'I want to ____ my English fluency.'",
                    listOf("improve", "introducing", "profession", "experience"),
                    0,
                    "'Improve' means to make something better.",
                    "'Improve' ka matlab behtar banana hai."
                ),
                DailyQuizQuestion(
                    "What does 'Profession' mean in Urdu?",
                    listOf("Chhutti", "Pesha / Rozgar", "Safar", "Imtehan"),
                    1,
                    "Profession means your career or line of work.",
                    "Profession ka matlab aapka pesha ya rozgar hai."
                ),
                DailyQuizQuestion(
                    "Pick the natural greeting sentence:",
                    listOf("I am very interesting in IT.", "I am very interested in IT.", "I interest in IT.", "I have interested in IT."),
                    1,
                    "Use 'interested in' for your feelings; 'interesting' describes the thing.",
                    "Apni dilchaspi batane ke liye 'interested in' use karein."
                ),
                DailyQuizQuestion(
                    "Complete the sentence: 'She ____ as an accountant in Dubai.'",
                    listOf("work", "working", "works", "is work"),
                    2,
                    "With 'he/she/it' in Present Simple, add '-s' to the verb ('works').",
                    "Present Simple mein 'he/she/it' ke sath verb ke aakhir mein 's' lagta hai ('works')."
                )
            )
        ),
        DailyLessonContent(
            dayNumber = 2,
            topicTitle = "Talking About Yesterday",
            grammarFocus = "Past Simple (went, met, did)",
            grammarTipEn = "Use Past Simple for finished actions at a specific past time like 'yesterday' or 'last week'.",
            grammarTipUr = "Jo kaam guzre hue waqt (yesterday, last week) mein mukammal ho gaya ho, us ke liye Past Simple ('went', 'met') use karein.",
            speakingPrompt = "Describe what you did yesterday from morning until evening in 4–5 sentences.",
            vocabulary = starterVocabulary.drop(3).take(5),
            quizQuestions = listOf(
                DailyQuizQuestion(
                    "Fix the mistake: 'I go to the office yesterday.'",
                    listOf("I goes to the office yesterday.", "I went to the office yesterday.", "I going to the office yesterday.", "I am go to the office yesterday."),
                    1,
                    "'Went' is the past form of 'go' for yesterday.",
                    "Kal (yesterday) ke liye 'go' ki jagah 'went' aayega."
                ),
                DailyQuizQuestion(
                    "Choose the correct past form: 'We ____ a great meeting this morning.'",
                    listOf("have", "has", "had", "having"),
                    2,
                    "'Had' is the past tense of 'have'.",
                    "Guzre waqt ke liye 'have' ka past 'had' hota hai."
                ),
                DailyQuizQuestion(
                    "What does 'Schedule' mean?",
                    listOf("Waqt ka nizam / Time table", "Ghalti", "Dost", "Khana"),
                    0,
                    "A schedule is your planned timetable.",
                    "Schedule ka matlab waqt ka nizam ya timetable hai."
                ),
                DailyQuizQuestion(
                    "Choose the natural question:",
                    listOf("Did you went home early?", "Did you go home early?", "Was you go home early?", "Do you went home early?"),
                    1,
                    "After 'Did', always use the base verb 'go', not 'went'.",
                    "'Did' ke baad hamesha verb ki pehli form 'go' aati hai."
                ),
                DailyQuizQuestion(
                    "Complete: 'After work, I ____ my friend for tea.'",
                    listOf("meet", "met", "meeting", "meets"),
                    1,
                    "'Met' is the past simple of 'meet'.",
                    "'Meet' ki past form 'met' hoti hai."
                )
            )
        )
    )

    val interviewRoles: List<InterviewRole> = listOf(
        InterviewRole("general", "General Job Interview", "Core HR & personality questions", "Welcome! Thank you for joining today. Could you briefly introduce yourself and tell me what motivated you to apply?", proOnly = false),
        InterviewRole("office", "Office Job", "Administration, teamwork & communication", "Hello! Tell me about your daily experience handling office tasks, schedules, or team coordination.", proOnly = false),
        InterviewRole("customer_service", "Customer Service", "Handling clients calmly & politely", "Welcome! Imagine an upset customer calls about a delayed delivery. How would you respond first?", proOnly = false),
        InterviewRole("sales", "Sales", "Pitching value & handling objections", "Hi! Tell me about a time you persuaded someone or helped a customer choose the right product.", proOnly = true),
        InterviewRole("it", "IT & Software", "Projects, debugging & technical clarity", "Welcome! Walk me through a technical project you built or a challenging bug you solved recently.", proOnly = true),
        InterviewRole("accounting", "Accounting & Finance", "Accuracy, reporting & compliance", "Good to meet you! How do you double-check financial accuracy when working under tight deadlines?", proOnly = true),
        InterviewRole("freelancer", "Freelancer", "Client discovery, scope & remote trust", "Hi! Pretend I'm an international client on a discovery call. Pitch your services and ask me one key question.", proOnly = true),
        InterviewRole("fresh_grad", "Fresh Graduate", "Potential, learning speed & campus projects", "Welcome! Since you recently graduated, tell me about a university project or internship that prepared you for work.", proOnly = false)
    )

    val defaultIeltsScenario = IeltsScenario(
        id = "ielts_standard_1",
        title = "Work, Hometown & Communication",
        part1Questions = listOf(
            "Let's begin Part 1. Do you work or are you a student right now, and what do you enjoy most about it?",
            "Tell me about your hometown. Has it changed much in recent years?"
        ),
        part2CueCardTitle = "Describe a skill you would like to learn or improve",
        part2BulletPoints = listOf(
            "What the skill is",
            "Why you want to learn or improve it",
            "How you practice or plan to learn it",
            "And explain how this skill will help your future."
        ),
        part3Questions = listOf(
            "Now for Part 3: Why do you think spoken English has become so important for international careers?",
            "Do you think AI tools will change how people learn languages over the next decade?"
        )
    )
}
