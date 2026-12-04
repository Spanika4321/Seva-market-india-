package com.foodrescueindia.app.ui.screens

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.foodrescueindia.app.R
import com.foodrescueindia.app.data.DataStore
import com.foodrescueindia.app.databinding.FragmentImpactBinding
import com.foodrescueindia.app.ui.common.toKgString
import com.foodrescueindia.app.ui.common.toLocaleString
import com.foodrescueindia.app.ui.common.StatCardView

/**
 * Impact tracker: meals rescued, food saved, CO2 avoided and people fed.
 */
class ImpactFragment : Fragment() {

    private var _binding: FragmentImpactBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentImpactBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        render()
    }

    override fun onStart() {
        super.onStart()
        render()
    }

    private fun render() {
        val user = (activity as? MainActivity)?.sessionUser ?: return
        val impact = DataStore.impactFor(user)
        val weekly = DataStore.weeklyImpactFor(user)

        binding.textHeroMeals.text = impact.mealsRescued.toLocaleString()
        binding.textEquivalence.text =
            getString(R.string.impact_equivalence, impact.mealsRescued.toLocaleString())

        binding.statFoodKg.setStat(R.drawable.ic_scale, impact.foodSavedKg.toKgString(), R.string.impact_kg)
        binding.statCo2.setStat(R.drawable.ic_leaf, impact.co2AvoidedKg.toKgString(), R.string.impact_co2)
        binding.statRescues.setStat(R.drawable.ic_check_circle, impact.rescuesCompleted.toLocaleString(), R.string.impact_rescues)
        binding.statPeople.setStat(R.drawable.ic_users, impact.peopleFed.toLocaleString(), R.string.impact_people)

        binding.textWeeklyDetail.text = getString(
            R.string.impact_weekly_summary,
            weekly.rescuesCompleted.toLocaleString(),
            weekly.mealsRescued.toLocaleString()
        )

        val goal = 20
        val progress = ((weekly.mealsRescued * 100) / goal).coerceAtMost(100)
        binding.progressWeekly.progress = progress
        binding.textWeeklyGoal.text = getString(
            R.string.impact_weekly_goal,
            weekly.mealsRescued.toLocaleString(), goal
        )

        binding.emptyState.visibility =
            if (impact.mealsRescued == 0) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
