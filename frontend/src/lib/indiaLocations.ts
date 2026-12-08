/**
 * States / union territories of India and the cities offered for each in address dropdowns.
 *
 * Madhya Pradesh (the showroom's state) lists all 55 districts plus nearby towns; other states list their main
 * cities. Anything missing can be typed with the dropdown's "Other" option, so this list never blocks an address.
 * To add cities, append them to the state's array (the UI sorts them).
 */
export const INDIA_LOCATIONS: Record<string, string[]> = {
  // ---- States ----
  'Andhra Pradesh': ['Anantapur', 'Chittoor', 'Eluru', 'Guntur', 'Kadapa', 'Kakinada', 'Kurnool', 'Machilipatnam', 'Nellore', 'Ongole', 'Rajahmundry', 'Srikakulam', 'Tirupati', 'Vijayawada', 'Visakhapatnam', 'Vizianagaram'],
  'Arunachal Pradesh': ['Bomdila', 'Itanagar', 'Naharlagun', 'Pasighat', 'Tawang', 'Ziro'],
  Assam: ['Bongaigaon', 'Dibrugarh', 'Dispur', 'Guwahati', 'Jorhat', 'Nagaon', 'Silchar', 'Tezpur', 'Tinsukia'],
  Bihar: ['Arrah', 'Begusarai', 'Bhagalpur', 'Bihar Sharif', 'Chapra', 'Darbhanga', 'Gaya', 'Hajipur', 'Katihar', 'Muzaffarpur', 'Patna', 'Purnia', 'Sasaram'],
  Chhattisgarh: ['Ambikapur', 'Bhilai', 'Bilaspur', 'Durg', 'Jagdalpur', 'Korba', 'Raigarh', 'Raipur', 'Rajnandgaon'],
  Goa: ['Mapusa', 'Margao', 'Panaji', 'Ponda', 'Vasco da Gama'],
  Gujarat: ['Ahmedabad', 'Anand', 'Bharuch', 'Bhavnagar', 'Bhuj', 'Gandhinagar', 'Godhra', 'Jamnagar', 'Junagadh', 'Mehsana', 'Morbi', 'Nadiad', 'Navsari', 'Porbandar', 'Rajkot', 'Surat', 'Vadodara', 'Valsad', 'Vapi'],
  Haryana: ['Ambala', 'Bhiwani', 'Faridabad', 'Gurugram', 'Hisar', 'Jind', 'Kaithal', 'Karnal', 'Kurukshetra', 'Panchkula', 'Panipat', 'Rewari', 'Rohtak', 'Sirsa', 'Sonipat', 'Yamunanagar'],
  'Himachal Pradesh': ['Bilaspur', 'Chamba', 'Dharamshala', 'Hamirpur', 'Kullu', 'Mandi', 'Manali', 'Shimla', 'Solan', 'Una'],
  Jharkhand: ['Bokaro Steel City', 'Deoghar', 'Dhanbad', 'Dumka', 'Giridih', 'Hazaribagh', 'Jamshedpur', 'Ranchi'],
  Karnataka: ['Ballari', 'Belagavi', 'Bengaluru', 'Bidar', 'Davanagere', 'Hassan', 'Hubballi-Dharwad', 'Kalaburagi', 'Mangaluru', 'Mysuru', 'Shivamogga', 'Tumakuru', 'Udupi', 'Vijayapura'],
  Kerala: ['Alappuzha', 'Kannur', 'Kochi', 'Kollam', 'Kottayam', 'Kozhikode', 'Malappuram', 'Palakkad', 'Thiruvananthapuram', 'Thrissur'],
  'Madhya Pradesh': [
    // All 55 districts
    'Agar Malwa', 'Alirajpur', 'Anuppur', 'Ashoknagar', 'Balaghat', 'Barwani', 'Betul', 'Bhind', 'Bhopal', 'Burhanpur',
    'Chhatarpur', 'Chhindwara', 'Damoh', 'Datia', 'Dewas', 'Dhar', 'Dindori', 'Guna', 'Gwalior', 'Harda', 'Indore',
    'Jabalpur', 'Jhabua', 'Katni', 'Khandwa', 'Khargone', 'Maihar', 'Mandla', 'Mandsaur', 'Mauganj', 'Morena',
    'Narmadapuram', 'Narsinghpur', 'Neemuch', 'Niwari', 'Pandhurna', 'Panna', 'Raisen', 'Rajgarh', 'Ratlam', 'Rewa',
    'Sagar', 'Satna', 'Sehore', 'Seoni', 'Shahdol', 'Shajapur', 'Sheopur', 'Shivpuri', 'Sidhi', 'Singrauli',
    'Tikamgarh', 'Ujjain', 'Umaria', 'Vidisha',
    // Towns around Dewas and Indore
    'Bagli', 'Depalpur', 'Hatpipliya', 'Kannod', 'Khategaon', 'Maksi', 'Mhow', 'Pithampur', 'Sanwer', 'Sonkatch', 'Tonk Khurd',
  ],
  Maharashtra: ['Ahmednagar', 'Akola', 'Amravati', 'Aurangabad', 'Dhule', 'Jalgaon', 'Kolhapur', 'Latur', 'Mumbai', 'Nagpur', 'Nanded', 'Nashik', 'Navi Mumbai', 'Pune', 'Sangli', 'Satara', 'Solapur', 'Thane'],
  Manipur: ['Bishnupur', 'Churachandpur', 'Imphal', 'Thoubal'],
  Meghalaya: ['Jowai', 'Shillong', 'Tura'],
  Mizoram: ['Aizawl', 'Champhai', 'Lunglei'],
  Nagaland: ['Dimapur', 'Kohima', 'Mokokchung', 'Tuensang'],
  Odisha: ['Balasore', 'Baripada', 'Berhampur', 'Bhubaneswar', 'Cuttack', 'Puri', 'Rourkela', 'Sambalpur'],
  Punjab: ['Amritsar', 'Bathinda', 'Firozpur', 'Hoshiarpur', 'Jalandhar', 'Ludhiana', 'Moga', 'Mohali', 'Pathankot', 'Patiala'],
  Rajasthan: ['Ajmer', 'Alwar', 'Banswara', 'Barmer', 'Bharatpur', 'Bhilwara', 'Bikaner', 'Chittorgarh', 'Jaipur', 'Jaisalmer', 'Jhalawar', 'Jodhpur', 'Kota', 'Pali', 'Sikar', 'Sri Ganganagar', 'Tonk', 'Udaipur'],
  Sikkim: ['Gangtok', 'Gyalshing', 'Mangan', 'Namchi'],
  'Tamil Nadu': ['Chennai', 'Coimbatore', 'Dindigul', 'Erode', 'Kanchipuram', 'Madurai', 'Salem', 'Thanjavur', 'Thoothukudi', 'Tiruchirappalli', 'Tirunelveli', 'Tiruppur', 'Vellore'],
  Telangana: ['Hyderabad', 'Karimnagar', 'Khammam', 'Mahbubnagar', 'Nalgonda', 'Nizamabad', 'Secunderabad', 'Warangal'],
  Tripura: ['Agartala', 'Dharmanagar', 'Udaipur'],
  'Uttar Pradesh': ['Agra', 'Aligarh', 'Ayodhya', 'Bareilly', 'Firozabad', 'Ghaziabad', 'Gorakhpur', 'Jhansi', 'Kanpur', 'Lucknow', 'Mathura', 'Meerut', 'Moradabad', 'Noida', 'Prayagraj', 'Saharanpur', 'Varanasi'],
  Uttarakhand: ['Dehradun', 'Haldwani', 'Haridwar', 'Nainital', 'Rishikesh', 'Roorkee', 'Rudrapur'],
  'West Bengal': ['Asansol', 'Bardhaman', 'Durgapur', 'Howrah', 'Kharagpur', 'Kolkata', 'Malda', 'Siliguri'],
  // ---- Union territories ----
  'Andaman and Nicobar Islands': ['Port Blair'],
  Chandigarh: ['Chandigarh'],
  'Dadra and Nagar Haveli and Daman and Diu': ['Daman', 'Diu', 'Silvassa'],
  Delhi: ['New Delhi', 'Delhi'],
  'Jammu and Kashmir': ['Anantnag', 'Baramulla', 'Jammu', 'Kathua', 'Srinagar', 'Udhampur'],
  Ladakh: ['Kargil', 'Leh'],
  Lakshadweep: ['Kavaratti'],
  Puducherry: ['Karaikal', 'Mahe', 'Puducherry', 'Yanam'],
}

export const INDIA_STATES = Object.keys(INDIA_LOCATIONS).sort((a, b) => a.localeCompare(b))

/** Cities for a state, A–Z; empty for a state not in the list (e.g. one typed before dropdowns existed). */
export function citiesOf(state: string): string[] {
  return [...new Set(INDIA_LOCATIONS[state] ?? [])].sort((a, b) => a.localeCompare(b))
}

/** The showroom is in Dewas, so new addresses start in this state. */
export const DEFAULT_STATE = 'Madhya Pradesh'
