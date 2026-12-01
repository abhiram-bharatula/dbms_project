import matplotlib.pyplot as plt
import matplotlib.patches as patches
from PIL import Image

def generate_er():
    fig, ax = plt.subplots(figsize=(18, 12), dpi=300)
    ax.set_xlim(0, 1800)
    ax.set_ylim(0, 1200)
    ax.axis('off')
    
    # Background color: clean light blueprint / slate
    fig.patch.set_facecolor('#F8FAFC')
    ax.set_facecolor('#F8FAFC')

    # Title
    ax.text(900, 1160, "MEDNEXUS — HOSPITAL MANAGEMENT SYSTEM", 
            fontsize=20, fontweight='bold', family='serif', ha='center', va='center', color='#0F172A')
    ax.text(900, 1125, "Entity-Relationship (ER) Schema Diagram with Table Constraints & Foreign Keys", 
            fontsize=12, family='sans-serif', ha='center', va='center', color='#475569')

    # Helper function to draw table box
    def draw_table(x, y, w, h, title, columns, header_color='#1E293B'):
        # Outer table box shadow
        shadow = patches.FancyBboxPatch((x+4, y-4), w, h, boxstyle="round,pad=0,rounding_size=8",
                                        facecolor='#CBD5E1', edgecolor='none', zorder=1)
        ax.add_patch(shadow)

        # Outer table box
        box = patches.FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0,rounding_size=8",
                                     facecolor='#FFFFFF', edgecolor='#94A3B8', linewidth=1.5, zorder=2)
        ax.add_patch(box)

        # Table Title Header box
        header_h = 36
        header = patches.FancyBboxPatch((x, y + h - header_h), w, header_h, 
                                        boxstyle="round,pad=0,rounding_size=8",
                                        facecolor=header_color, edgecolor='none', zorder=3)
        ax.add_patch(header)
        # Rectangular bottom for header so it connects seamlessly
        rect_h = patches.Rectangle((x, y + h - header_h), w, 10, facecolor=header_color, edgecolor='none', zorder=3)
        ax.add_patch(rect_h)

        ax.text(x + w/2, y + h - header_h/2, title, fontsize=11, fontweight='bold', 
                color='#FFFFFF', ha='center', va='center', family='sans-serif', zorder=4)

        # Column list
        start_y = y + h - header_h - 16
        for col in columns:
            is_pk = "PK" in col
            is_fk = "FK" in col
            
            # Text color
            t_color = '#0F172A'
            f_weight = 'normal'
            if is_pk:
                badge_color = '#DC2626'
                f_weight = 'bold'
            elif is_fk:
                badge_color = '#2563EB'
                f_weight = 'bold'
            else:
                badge_color = '#64748B'

            # Column text
            ax.text(x + 14, start_y, col, fontsize=9, family='monospace', 
                    fontweight=f_weight, color=t_color, va='center', zorder=4)
            start_y -= 20

    # Tables definitions
    # 1. DEPARTMENT (top left)
    draw_table(80, 850, 260, 160, "DEPARTMENT", [
        "[PK] dept_id: NUMBER(5)",
        "     dept_name: VARCHAR2(60) UQ",
        "     description: VARCHAR2(200)",
        "--- Constraints ---",
        "CK: length(dept_name) >= 2"
    ], header_color='#0284C7')

    # 2. DOCTOR (middle left)
    draw_table(80, 480, 280, 270, "DOCTOR", [
        "[PK] doctor_id: NUMBER(7)",
        "[FK] dept_id: NUMBER(5)",
        "     full_name: VARCHAR2(100)",
        "     username: VARCHAR2(40) UQ",
        "     password: VARCHAR2(100)",
        "     specialization: VARCHAR2(80)",
        "     phone: VARCHAR2(15)",
        "     email: VARCHAR2(100)",
        "--- Constraints ---",
        "CK: phone ~ 10 digits",
        "CK: email valid format"
    ], header_color='#0F766E')

    # 3. RECEPTIONIST (bottom left)
    draw_table(80, 140, 280, 240, "RECEPTIONIST", [
        "[PK] recep_id: NUMBER(7)",
        "     full_name: VARCHAR2(100)",
        "     username: VARCHAR2(40) UQ",
        "     password: VARCHAR2(100)",
        "     phone: VARCHAR2(15)",
        "     email: VARCHAR2(100)",
        "--- Constraints ---",
        "CK: phone ~ 10 digits",
        "CK: username len >= 3"
    ], header_color='#4338CA')

    # 4. ADMIN_HOSPITAL (far top right)
    draw_table(1440, 880, 280, 170, "ADMIN_HOSPITAL", [
        "[PK] admin_id: NUMBER(7)",
        "     username: VARCHAR2(100) UQ",
        "     password: VARCHAR2(100)",
        "--- Constraints ---",
        "CK: username len >= 3",
        "CK: password len >= 4"
    ], header_color='#6D28D9')

    # 5. PATIENT (top middle)
    draw_table(640, 850, 280, 210, "PATIENT", [
        "[PK] patient_id: NUMBER(7)",
        "     full_name: VARCHAR2(100)",
        "     gender: VARCHAR2(10)",
        "     dob: DATE",
        "     phone: VARCHAR2(15)",
        "     address: VARCHAR2(200)",
        "--- Constraints ---",
        "CK: gender in (M, F, Other)",
        "CK: phone ~ 10 digits"
    ], header_color='#EA580C')

    # 6. APPOINTMENT (center)
    draw_table(640, 470, 300, 270, "APPOINTMENT", [
        "[PK] appt_id: NUMBER(10)",
        "[FK] patient_id: NUMBER(7)",
        "[FK] doctor_id: NUMBER(7)",
        "     appt_date: DATE",
        "     appt_time: VARCHAR2(5)",
        "     status: VARCHAR2(15)",
        "     created_by: VARCHAR2(20)",
        "--- Constraints ---",
        "CK: status (BOOKED,COMPLETED,CANCELLED)",
        "CK: appt_time 'HH24:MI'"
    ], header_color='#0369A1')

    # 7. MEDICAL_RECORD (bottom middle)
    draw_table(640, 110, 300, 270, "MEDICAL_RECORD", [
        "[PK] record_id: NUMBER(10)",
        "[FK] appt_id: NUMBER(10)",
        "[FK] patient_id: NUMBER(7)",
        "[FK] doctor_id: NUMBER(7)",
        "     diagnosis: VARCHAR2(500)",
        "     prescription: VARCHAR2(500)",
        "     notes: VARCHAR2(500)",
        "     record_date: DATE",
        "--- Constraints ---",
        "CK: diagnosis NOT empty"
    ], header_color='#047857')

    # 8. BILL (center right)
    draw_table(1160, 480, 290, 250, "BILL", [
        "[PK] bill_id: NUMBER(10)",
        "[FK] patient_id: NUMBER(7)",
        "[FK] appt_id: NUMBER(10)",
        "     amount: NUMBER(10,2)",
        "     bill_date: DATE",
        "     status: VARCHAR2(10)",
        "--- Constraints ---",
        "CK: status in (PAID, UNPAID)",
        "CK: amount > 0"
    ], header_color='#B45309')

    # Helper function to draw relationship connector lines
    def draw_relation(start, end, label, card_start="1", card_end="N", rad=0.0):
        # Draw curved or straight arrow
        arrow = patches.FancyArrowPatch(start, end,
                                       connectionstyle=f"arc3,rad={rad}",
                                       arrowstyle="-|>", mutation_scale=14,
                                       linewidth=2, color='#334155', zorder=5)
        ax.add_patch(arrow)
        
        # Midpoint calculation
        mid_x = (start[0] + end[0]) / 2 + (rad * 40)
        mid_y = (start[1] + end[1]) / 2
        
        # Label box
        ax.text(mid_x, mid_y, label, fontsize=8, fontweight='bold',
                color='#1E293B', ha='center', va='center',
                bbox=dict(boxstyle="round,pad=0.3", facecolor='#F1F5F9', edgecolor='#94A3B8', alpha=0.95),
                zorder=6)
        
        # Cardinality tags
        ax.text(start[0], start[1] + 12, card_start, fontsize=9, fontweight='bold', color='#1E40AF', zorder=6)
        ax.text(end[0] - 15, end[1] + 12, card_end, fontsize=9, fontweight='bold', color='#B91C1C', zorder=6)

    # 1. DEPARTMENT (1) -> DOCTOR (N)
    draw_relation((210, 850), (210, 750), "employs (dept_id)", "1", "N")

    # 2. DOCTOR (1) -> APPOINTMENT (N)
    draw_relation((360, 615), (640, 615), "conducts (doctor_id)", "1", "N")

    # 3. PATIENT (1) -> APPOINTMENT (N)
    draw_relation((780, 850), (780, 740), "books (patient_id)", "1", "N")

    # 4. APPOINTMENT (1) -> MEDICAL_RECORD (1..N)
    draw_relation((780, 470), (780, 380), "generates (appt_id)", "1", "N")

    # 5. PATIENT (1) -> BILL (N)
    draw_relation((920, 950), (1260, 730), "billed to (patient_id)", "1", "N", rad=0.15)

    # 6. APPOINTMENT (1) -> BILL (1)
    draw_relation((940, 605), (1160, 605), "charges for (appt_id)", "1", "1")

    # 7. DOCTOR (1) -> MEDICAL_RECORD (N) (curved line on the left)
    draw_relation((160, 480), (640, 220), "diagnoses (doctor_id)", "1", "N", rad=-0.2)

    # Legend & Meta Box (bottom right)
    legend_box = patches.FancyBboxPatch((1160, 110), 560, 260, boxstyle="round,pad=0,rounding_size=8",
                                       facecolor='#FFFFFF', edgecolor='#CBD5E1', linewidth=1.5, zorder=2)
    ax.add_patch(legend_box)
    
    ax.text(1180, 340, "RELATIONSHIP & INTEGRITY SUMMARY", fontsize=11, fontweight='bold', color='#0F172A')
    
    legends = [
        "[PK] Primary Key (Unique identifier, NOT NULL)",
        "[FK] Foreign Key (Referential integrity constraint)",
        "[UQ] Unique constraint (No duplicates allowed)",
        "CHECK: Field-level domain validation (Regex/Values)",
        "1 : N  -> One-to-Many Relationship (e.g. 1 Doctor has many Appointments)",
        "1 : 1  -> One-to-One / Specific Link (e.g. 1 Appointment has 1 Consultation Bill)",
        "Sequences used: seq_department, seq_doctor, seq_patient, seq_receptionist,",
        "                seq_appointment, seq_medical_record, seq_bill (Oracle 11g)",
        "RBAC Roles: ADMIN_HOSPITAL, DOCTOR, RECEPTIONIST"
    ]
    
    ly = 310
    for item in legends:
        ax.text(1180, ly, item, fontsize=8.5, family='sans-serif', color='#334155')
        ly -= 22

    plt.tight_layout()
    output_path = "c:/ABHI/MINI_PROJECT/dbms_project/er_diagram.png"
    plt.savefig(output_path, dpi=300, bbox_inches='tight')
    plt.close()
    print("ER diagram generated successfully at:", output_path)

if __name__ == "__main__":
    generate_er()
