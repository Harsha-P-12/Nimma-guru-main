package com.example.nimmaguru

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.toObjects

object FirebaseHelper {

    private val db = FirebaseFirestore.getInstance()

    fun addTutor(tutor: TutorModel) {
        db.collection("tutors")
            .document(tutor.id)
            .set(tutor)
    }

    fun getTutors(onResult: (List<TutorModel>) -> Unit) {
        db.collection("tutors")
            .get()
            .addOnSuccessListener { result ->
                val list = result.toObjects(TutorModel::class.java)
                onResult(list)
            }
            .addOnFailureListener {
                onResult(emptyList())
            }
    }

    fun addStudent(student: StudentModel) {
        db.collection("students")
            .document(student.id)
            .set(student)
    }

    fun getStudents(onResult: (List<StudentModel>) -> Unit) {
        db.collection("students")
            .get()
            .addOnSuccessListener { result ->
                val list = result.toObjects(StudentModel::class.java)
                onResult(list)
            }
            .addOnFailureListener {
                onResult(emptyList())
            }
    }

    // --- Scheduling Features ---

    fun addAvailabilitySlot(guruId: String, slot: AvailabilitySlot) {
        db.collection("users").document(guruId)
            .collection("availability").document(slot.id)
            .set(slot)
    }

    fun deleteAvailabilitySlot(guruId: String, slotId: String) {
        db.collection("users").document(guruId)
            .collection("availability").document(slotId)
            .delete()
    }

    fun listenToAvailability(guruId: String, onUpdate: (List<AvailabilitySlot>) -> Unit): ListenerRegistration {
        return db.collection("users").document(guruId)
            .collection("availability")
            .addSnapshotListener { snapshot, _ ->
                val slots = snapshot?.toObjects(AvailabilitySlot::class.java) ?: emptyList()
                onUpdate(slots)
            }
    }

    fun bookSession(session: Session, slotId: String, onResult: (Boolean) -> Unit) {
        val slotRef = db.collection("users").document(session.guruId)
            .collection("availability").document(slotId)
        val sessionRef = db.collection("sessions").document(session.id)

        db.runTransaction { transaction ->
            val snapshot = transaction.get(slotRef)
            val isBooked = snapshot.getBoolean("isBooked") ?: false
            
            if (!isBooked) {
                transaction.update(slotRef, "isBooked", true, "bookedBy", session.studentId)
                transaction.set(sessionRef, session)
                true
            } else {
                false
            }
        }.addOnSuccessListener { result ->
            onResult(result)
        }.addOnFailureListener {
            onResult(false)
        }
    }

    fun listenToSessions(userId: String, isGuru: Boolean, onUpdate: (List<Session>) -> Unit): ListenerRegistration {
        val query = if (isGuru) {
            db.collection("sessions").whereEqualTo("guruId", userId)
        } else {
            db.collection("sessions").whereEqualTo("studentId", userId)
        }

        return query.addSnapshotListener { snapshot, _ ->
            val sessions = snapshot?.toObjects(Session::class.java) ?: emptyList()
            onUpdate(sessions)
        }
    }
}
