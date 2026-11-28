# Purdue_Pete-s_Plate
This repo is Purdue Pete's plate, a Python-based terminal application built for Purdue Indy students to track their daily macros, view the Tower Dining menu, and calculate meal recommendations. 
*(Note: A full PWA frontend using JS/HTML/CSS is planned for the future).*
# The problem
Tower dining menu data is stored on a website, which can be annoying to search up, open and navigate every day. Tracking macros using the static website is difficult and needs to be done separately.
# How it works
The program scrapes menu data from https://dineoncampus.com/iuindy/whats-on-the-menu/tower-dining. It stores it in a txt file and pulls out the more important macros (protein, carbs, fat ...) and then, if it's the user's first time opening the app, prompts them to set up a "goal" on how many meals a day, bulk/cut/maintain goal (body composition) and uses a "greedy algorithm" to recommend the user meals according to their selection, displaying both the macros and how many servings a user should have per meal. The user can then log their meals and check what their daily intake look like based on what they logged.

<img width="1162" height="778" alt="System Diagram" src="https://github.com/user-attachments/assets/828f3b81-dca1-4d30-8e28-0530ae579c16" />

# Tech Stack
Python backend
terminal frontend
local .txt file storage

Note: In the future when the full front-end is being built, TS and vanilla html/css will be part of the tech stack.


#Device
Anything, with a working browser.

# Instructions
Install python with "pip install python"
Clone the github repository from the browser under the green "code" option. 
Cd into Purdue_Pete-s_Plate
Create a python virtual environment using "python3 -m venv venv" inside the working folder.
Activate the virtual environment
On Mac / Linux / WSL use : "source venv/bin/activate"
On Windows (Command Prompt / PowerShell): ".\venv\Scripts\activate"
This project uses curl_cffi to bypass Web Application Firewalls (WAF) during the API scraping process. Install it via "pip install curl_cffi"

Go to \pyscripts and run user.py. use "python user.py" in your terminal. You will first see on-screen instructions to setting up your "user profile" and once finished, run app.py "python app.py" in your terminal.

<img width="646" height="50" alt="image" src="https://github.com/user-attachments/assets/78f1da0b-df6c-4697-9da9-0c5e507f3bf5" />
<img width="623" height="69" alt="image" src="https://github.com/user-attachments/assets/085a9aa3-91b9-4321-ad77-a916ae0d6476" />
<img width="654" height="432" alt="image" src="https://github.com/user-attachments/assets/79ade2ea-bf42-44ac-9c03-e8b7400bada9" />


# Roadmap
* [x] Set up isolated Python virtual environment (`venv`) and configure `.gitignore`
* [x] Initialize Git repository and establish the `MVP` development branch
* [x] Build `scraper.py` using `curl_cffi` to bypass WAF constraints and fetch Tower Dining API data
* [x] Extract and save a local static snapshot of the raw JSON payload to `tower_menu_data.txt`
* [x] Build `parser.py` to flatten the nested Chartwells JSON structure into a clean macro schema
* [x] Build `user.py` to handle the first-time terminal onboarding questionnaire
* [x] Implement Mifflin-St Jeor TDEE math and macro target calculations for Cut, Bulk, and Maintain states
* [x] Save calculated onboarding targets locally to `user_data.txt`
* [x] Build `recommendation.py` using a greedy algorithm to sort and select items prioritized by protein density
* [x] Build `app.py` to route user logic and display the recommended plate alongside the full numbered menu
* [x] Implement comma-separated terminal logging input for individual or bulk meal selections
* [x] Save logged meals to `logged_meals.json` complete with `datetime` timestamps
* [x] Execute phase one Git branching workflow (Merge `MVP` to `main`)
* [x] Execute phase two Git branching workflow (Branch `feature-logging` and merge to `main`)

# Demo Video
https://drive.google.com/file/d/1vjaSIPm6Xe1CxJdsj4JHcI0-6BbpMs9D/view?usp=drive_link
