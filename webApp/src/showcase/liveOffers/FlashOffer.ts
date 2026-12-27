export interface FlashOffer {
  id: string;
  title: string;
  description: string;
  discount_label: string;
  original_price: string | null;
  deal_price: string;
  image_url: string;
  starts_at: string;
  ends_at: string;
  max_claims: number;
  claimed_count: number;
  remaining_slots: number;
  store_id: string;
  store_name: string;
  store_logo: string;
  locality: string;
  district: string;
  latitude: number | null;
  longitude: number | null;
  distance_km?: number;
  distance_label?: string;
}

export interface FlashOffersApiResponse {
  count: number;
  radius_km: number;
  results: FlashOffer[];
}
