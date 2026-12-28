# Purdue_Pete-s_Plate
This repo is Purdue Pete's plate, a Python-based terminal application built for Purdue Indy students to track their daily macros, view the Tower Dining menu, and calculate meal recommendations. 
*(Note: A full PWA frontend using JS/HTML/CSS is planned for the future).*
# The problem
Tower dining menu data is stored on a website, which can be annoying to search up, open and navigate every day. Tracking macros using the static website is difficult and needs to be done separately.
# How it works
The program fetches the live Tower Dining menu from https://dineoncampus.com/iuindy/whats-on-the-menu/tower-dining, replaces the old menu snapshot, and parses the active meal period with calories, protein, carbs, and fat. Purdue time controls the schedule: breakfast starts at 7 AM, lunch at 11 AM, and dinner at 4 PM. If the current date has no published period, the app displays that Tower Dining is closed. On first use, it prompts the user to set a bulk/cut/maintain goal and meal count. The terminal app recommends the active meal plate, logs the selected items, and recalculates later targets from all logged macros. Meal logs and the daily summary retain only the current day.

<img width="1162" height="778" alt="System Diagram" src="https://github.com/user-attachments/assets/828f3b81-dca1-4d30-8e28-0530ae579c16" />

# Tech Stack
Python backend
terminal frontend
local .txt file storage

The proposed [Supabase data model](docs/SUPABASE_DATA_MODEL.md) and
[database visual](docs/DB_VISUAL.jpg) define the user, menu, meal-log, and
daily-summary storage lifecycle.

The initial [Supabase project scaffold](supabase/README.md) is ready to link to
the new project and push with the Supabase CLI.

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
Install the project dependencies with `python -m pip install -r requirements.txt`. This installs `curl_cffi` for the API scrape and `tzdata` for Purdue timezone support on Windows/Python installations without system timezone data.

Go to \pyscripts and run user.py. use "python user.py" in your terminal. You will first see on-screen instructions to setting up your "user profile" and once finished, run app.py "python app.py" in your terminal.

<img width="646" height="50" alt="image" src="https://github.com/user-attachments/assets/78f1da0b-df6c-4697-9da9-0c5e507f3bf5" />
<img width="623" height="69" alt="image" src="https://github.com/user-attachments/assets/085a9aa3-91b9-4321-ad77-a916ae0d6476" />
<img width="654" height="432" alt="image" src="https://github.com/user-attachments/assets/79ade2ea-bf42-44ac-9c03-e8b7400bada9" />


# Roadmap
* [x] Set up isolated Python virtual environment (`venv`) and configure `.gitignore`
* [x] Initialize Git repository and establish the `MVP` development branch
* [x] Build `scraper.py` using `curl_cffi` to bypass WAF constraints and fetch the current Tower Dining API data
* [x] Replace the old menu snapshot with the current-day raw JSON payload in `tower_menu_data.txt`
* [x] Build `parser.py` to flatten breakfast/lunch/dinner Chartwells periods into a clean macro schema
* [x] Build `user.py` to handle the first-time terminal onboarding questionnaire
* [x] Implement Mifflin-St Jeor TDEE math and macro target calculations for Cut, Bulk, and Maintain states
* [x] Save calculated onboarding targets locally to `user_data.txt`
* [x] Build `recommendations.py` to select items and recalculate remaining calorie/protein/carb/fat targets
* [x] Build `app.py` to route user logic and display the recommended plate alongside the full numbered menu
* [x] Implement comma-separated terminal logging input for individual or bulk meal selections
* [x] Save current-day meal logs and a current-day macro summary
* [x] Execute phase one Git branching workflow (Merge `MVP` to `main`)
* [x] Execute phase two Git branching workflow (Branch `feature-logging` and merge to `main`)

# Demo Video
https://drive.google.com/file/d/1vjaSIPm6Xe1CxJdsj4JHcI0-6BbpMs9D/view?usp=drive_link
